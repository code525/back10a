package freight.atexproject.service;

import freight.atexproject.dtos.*;
import freight.atexproject.enums.MessageParentType;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface MessageService {
    MessageResponse sendMessage(SendMessageRequest request, MultipartFile attachment, String senderEmail);
    List<MessageResponse> getThread(MessageParentType parentType, UUID parentId, UUID supplierId, String requesterEmail);
    void markThreadRead(MessageParentType parentType, UUID parentId, UUID supplierId, String requesterEmail);
    List<ConversationSummaryResponse> getMyConversations(String requesterEmail);
    List<MessageResponse> searchMyMessages(String requesterEmail, String query);
}