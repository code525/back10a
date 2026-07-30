package freight.atexproject.controllers;

import freight.atexproject.dtos.*;
import freight.atexproject.enums.MessageParentType;
import freight.atexproject.service.MessageService;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.MalformedURLException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping(consumes = "multipart/form-data")
    @PreAuthorize("hasAnyRole('BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<MessageResponse>> sendMessage(
            @RequestParam MessageParentType parentType,
            @RequestParam UUID parentId,
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false) String content,
            @RequestParam(required = false) MultipartFile attachment,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        SendMessageRequest request = SendMessageRequest.builder()
                .parentType(parentType)
                .parentId(parentId)
                .supplierId(supplierId)
                .content(content)
                .build();

        MessageResponse response = messageService.sendMessage(request, attachment, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response, "Message sent"));
    }

    @GetMapping("/thread")
    @PreAuthorize("hasAnyRole('ADMIN', 'BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<List<MessageResponse>>> getThread(
            @RequestParam MessageParentType parentType,
            @RequestParam UUID parentId,
            @RequestParam UUID supplierId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        List<MessageResponse> response = messageService.getThread(parentType, parentId, supplierId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PatchMapping("/thread/read")
    @PreAuthorize("hasAnyRole('BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<Void>> markThreadRead(
            @RequestParam MessageParentType parentType,
            @RequestParam UUID parentId,
            @RequestParam UUID supplierId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        messageService.markThreadRead(parentType, parentId, supplierId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(null, "Thread marked as read"));
    }

    @GetMapping("/conversations")
    @PreAuthorize("hasAnyRole('BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<List<ConversationSummaryResponse>>> getMyConversations(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        List<ConversationSummaryResponse> response = messageService.getMyConversations(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('BUYER', 'SUPPLIER')")
    public ResponseEntity<ApiResponse<List<MessageResponse>>> searchMessages(
            @RequestParam String q,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        List<MessageResponse> response = messageService.searchMyMessages(userDetails.getUsername(), q);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/attachments/{filename}")
    public ResponseEntity<Resource> getAttachment(@PathVariable String filename) throws MalformedURLException {
        Path filePath = Paths.get("uploads/messages").resolve(filename);
        Resource resource = new UrlResource(filePath.toUri());
        if (!resource.exists()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .body(resource);
    }
}