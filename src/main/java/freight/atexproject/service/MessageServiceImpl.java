package freight.atexproject.service;

import freight.atexproject.dtos.*;
import freight.atexproject.entity.*;
import freight.atexproject.enums.MessageParentType;
import freight.atexproject.enums.NotificationType;
import freight.atexproject.enums.Role;
import freight.atexproject.exceptions.BusinessException;
import freight.atexproject.exceptions.ResourceNotFoundException;
import freight.atexproject.repository.*;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class MessageServiceImpl implements MessageService {

    private static final List<String> ALLOWED_EXTENSIONS =
            List.of("jpg", "jpeg", "png", "webp", "pdf", "doc", "docx", "xls", "xlsx");

    private final MessageRepository messageRepository;
    private final RfqRepository rfqRepository;
    private final InquiryRepository inquiryRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;

    public MessageServiceImpl(
            MessageRepository messageRepository,
            RfqRepository rfqRepository,
            InquiryRepository inquiryRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            SimpMessagingTemplate messagingTemplate
    ) {
        this.messageRepository = messageRepository;
        this.rfqRepository = rfqRepository;
        this.inquiryRepository = inquiryRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    @Transactional
    public MessageResponse sendMessage(SendMessageRequest request, MultipartFile attachment, String senderEmail) {
        User sender = loadUser(senderEmail);

        if (request.content() == null || request.content().isBlank()) {
            if (attachment == null || attachment.isEmpty()) {
                throw new BusinessException("A message must have text content or an attachment");
            }
        }

        User buyer;
        User supplier;
        String parentTitle;

        if (request.parentType() == MessageParentType.RFQ) {
            Rfq rfq = rfqRepository.findById(request.parentId())
                    .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", request.parentId()));
            buyer = rfq.getBuyer();
            parentTitle = rfq.getTitle();
            supplier = resolveSupplier(sender, buyer, request.supplierId());
        } else {
            Inquiry inquiry = inquiryRepository.findById(request.parentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Inquiry", "id", request.parentId()));
            buyer = inquiry.getBuyer();
            parentTitle = inquiry.getTitle();
            supplier = inquiry.getProduct().getSupplier();
            if (!sender.getId().equals(buyer.getId()) && !sender.getId().equals(supplier.getId())) {
                throw new BusinessException("Access denied: you are not a party to this inquiry");
            }
        }

        String attachmentUrl = null;
        String attachmentName = null;
        if (attachment != null && !attachment.isEmpty()) {
            String[] stored = storeAttachment(attachment);
            attachmentUrl = stored[0];
            attachmentName = stored[1];
        }

        Message message = Message.builder()
                .parentType(request.parentType())
                .parentId(request.parentId())
                .supplier(supplier)
                .sender(sender)
                .content(request.content())
                .attachmentUrl(attachmentUrl)
                .attachmentName(attachmentName)
                .build();

        Message saved = messageRepository.save(message);

        User recipient = sender.getId().equals(buyer.getId()) ? supplier : buyer;

        // --- Push temps réel du message au destinataire ---
        MessageResponse forRecipient = toResponse(saved, recipient.getId());
        messagingTemplate.convertAndSendToUser(
                recipient.getEmail(),
                "/queue/messages",
                forRecipient
        );

        // Notifie l'autre partie (badge/notification existante)
        notificationService.send(
                recipient,
                NotificationType.MESSAGE_RECEIVED,
                "Nouveau message concernant \"" + parentTitle + "\"",
                request.parentId(),
                request.parentType().name()
        );

        return toResponse(saved, sender.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<MessageResponse> getThread(
            MessageParentType parentType, UUID parentId, UUID supplierId, String requesterEmail
    ) {
        User requester = loadUser(requesterEmail);
        assertCanAccessThread(parentType, parentId, supplierId, requester);

        return messageRepository.findByParentTypeAndParentIdAndSupplierIdOrderByCreatedAtAsc(parentType, parentId, supplierId)
                .stream()
                .map(m -> toResponse(m, requester.getId()))
                .toList();
    }

    @Override
    @Transactional
    public void markThreadRead(MessageParentType parentType, UUID parentId, UUID supplierId, String requesterEmail) {
        User requester = loadUser(requesterEmail);
        assertCanAccessThread(parentType, parentId, supplierId, requester);

        List<Message> messages = messageRepository.findByParentTypeAndParentIdAndSupplierIdOrderByCreatedAtAsc(parentType, parentId, supplierId);
        LocalDateTime now = LocalDateTime.now();
        messages.stream()
                .filter(m -> !m.getSender().getId().equals(requester.getId()) && m.getReadAt() == null)
                .forEach(m -> m.setReadAt(now));
        messageRepository.saveAll(messages);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConversationSummaryResponse> getMyConversations(String requesterEmail) {
        User requester = loadUser(requesterEmail);

        Set<List<Object>> threadKeys = new LinkedHashSet<>();

        if (requester.getRole() == Role.SUPPLIER) {
            for (Object[] row : messageRepository.findThreadKeysAsSupplier(requester.getId())) {
                threadKeys.add(List.of(row[0], row[1], row[2]));
            }
        } else if (requester.getRole() == Role.BUYER) {
            for (Object[] row : messageRepository.findRfqThreadKeysAsBuyer(requester.getId())) {
                threadKeys.add(List.of(row[0], row[1], row[2]));
            }
            for (Object[] row : messageRepository.findInquiryThreadKeysAsBuyer(requester.getId())) {
                threadKeys.add(List.of(row[0], row[1], row[2]));
            }
        }

        List<ConversationSummaryResponse> result = new ArrayList<>();
        for (List<Object> key : threadKeys) {
            MessageParentType parentType = (MessageParentType) key.get(0);
            UUID parentId = (UUID) key.get(1);

            Message last = messageRepository.findLastMessage(parentType, parentId, (UUID) key.get(2));
            if (last == null) continue;

            long unread = messageRepository.countByParentTypeAndParentIdAndSupplierIdAndSenderIdNotAndReadAtIsNull(
                    parentType, parentId, (UUID) key.get(2), requester.getId()
            );

            String parentTitle;
            String parentRef;
            User buyer;

            if (parentType == MessageParentType.RFQ) {
                Rfq rfq = rfqRepository.findById(parentId).orElse(null);
                if (rfq == null) continue;
                parentTitle = rfq.getTitle();
                parentRef = rfq.getReferenceNumber();
                buyer = rfq.getBuyer();
            } else {
                Inquiry inquiry = inquiryRepository.findById(parentId).orElse(null);
                if (inquiry == null) continue;
                parentTitle = inquiry.getTitle();
                parentRef = inquiry.getReferenceNumber();
                buyer = inquiry.getBuyer();
            }

            User supplier = last.getSupplier();
            User otherParty = requester.getRole() == Role.SUPPLIER ? buyer : supplier;

            String otherPartyName =
                    otherParty.getFirstName() + " " + otherParty.getLastName();

            String companyName = otherParty.getCompanyName();

            String preview = last.getContent() != null
                    ? (last.getContent().length() > 80 ? last.getContent().substring(0, 80) + "..." : last.getContent())
                    : "📎 " + last.getAttachmentName();

            result.add(ConversationSummaryResponse.builder()
                    .parentType(parentType)
                    .parentId(parentId)
                    .parentTitle(parentTitle)
                    .parentReferenceNumber(parentRef)
                    .supplierId((UUID) key.get(2))
                    .otherPartyName(otherPartyName)
                    .companyName(companyName)
                    .lastMessagePreview(preview)
                    .lastMessageAt(last.getCreatedAt())
                    .unreadCount(unread)
                    .build());
        }

        result.sort((a, b) -> b.lastMessageAt().compareTo(a.lastMessageAt()));
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MessageResponse> searchMyMessages(String requesterEmail, String query) {
        User requester = loadUser(requesterEmail);
        return messageRepository.searchMyMessages(requester.getId(), query).stream()
                .map(m -> toResponse(m, requester.getId()))
                .toList();
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private User resolveSupplier(User sender, User buyer, UUID requestedSupplierId) {
        if (sender.getRole() == Role.SUPPLIER) {
            return sender;
        }
        if (requestedSupplierId == null) {
            throw new BusinessException("supplierId is required when sending a message as a buyer on a RFQ");
        }
        return userRepository.findById(requestedSupplierId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", requestedSupplierId));
    }

    private void assertCanAccessThread(MessageParentType parentType, UUID parentId, UUID supplierId, User requester) {
        boolean isSupplierParty = requester.getId().equals(supplierId);
        boolean isAdmin = requester.getRole() == Role.ADMIN;

        User buyer;
        if (parentType == MessageParentType.RFQ) {
            Rfq rfq = rfqRepository.findById(parentId)
                    .orElseThrow(() -> new ResourceNotFoundException("RFQ", "id", parentId));
            buyer = rfq.getBuyer();
        } else {
            Inquiry inquiry = inquiryRepository.findById(parentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Inquiry", "id", parentId));
            buyer = inquiry.getBuyer();
        }

        boolean isBuyerParty = requester.getId().equals(buyer.getId());

        if (!isSupplierParty && !isBuyerParty && !isAdmin) {
            throw new BusinessException("Access denied: you are not a party to this conversation");
        }
    }

    private String[] storeAttachment(MultipartFile file) {
        String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());
        if (extension == null || !ALLOWED_EXTENSIONS.contains(extension.toLowerCase())) {
            throw new BusinessException("File type not allowed: ." + extension);
        }

        try {
            Path uploadDir = Paths.get("uploads/messages");
            Files.createDirectories(uploadDir);

            String storedFilename = UUID.randomUUID() + "." + extension;
            Path filePath = uploadDir.resolve(storedFilename);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            String url = "/api/messages/attachments/" + storedFilename;
            return new String[]{url, file.getOriginalFilename()};
        } catch (IOException e) {
            throw new BusinessException("Failed to store attachment: " + e.getMessage());
        }
    }

    private MessageResponse toResponse(Message m, UUID requesterId) {
        String senderName =
                m.getSender().getFirstName() + " " + m.getSender().getLastName();

        return MessageResponse.builder()
                .id(m.getId())
                .parentType(m.getParentType())
                .parentId(m.getParentId())
                .supplierId(m.getSupplier().getId())
                .senderId(m.getSender().getId())
                .senderName(senderName)
                .sentByMe(m.getSender().getId().equals(requesterId))
                .content(m.getContent())
                .attachmentUrl(m.getAttachmentUrl())
                .attachmentName(m.getAttachmentName())
                .read(m.getReadAt() != null)
                .createdAt(m.getCreatedAt())
                .build();
    }

    private User loadUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}