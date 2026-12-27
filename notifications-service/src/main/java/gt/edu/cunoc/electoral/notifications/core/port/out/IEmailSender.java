package gt.edu.cunoc.electoral.notifications.core.port.out;


// Entrega de texto plano por un servicio externo
public interface IEmailSender {
    void send(String recipient, String subject, String body);
}
