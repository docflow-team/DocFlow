package at.fhtw.docflow.document.application;

public interface DocumentMessageService {

    void publishMessage(Long documentId, String objectKey);

    class PublishException extends RuntimeException {
        public PublishException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
