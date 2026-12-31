package gt.edu.cunoc.electoral.notifications.infrastructure.email;

import gt.edu.cunoc.electoral.configuration.MailProperties;
import gt.edu.cunoc.electoral.notifications.core.port.out.IEmailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

// Entrega por SMTP con el remitente configurado para la aplicación
@Component
class SmtpEmailSender implements IEmailSender {
    private final JavaMailSender mail;
    private final MailProperties properties;

    SmtpEmailSender(JavaMailSender mail, MailProperties properties) {
        this.mail = mail;
        this.properties = properties;
    }

    @Override
    public void send(String recipient, String subject, String body) {
        var message = new SimpleMailMessage();
        message.setFrom(properties.from());
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(body);
        mail.send(message);
    }
}
