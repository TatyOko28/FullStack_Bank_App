package com.digitalbank.notification.mapper;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.digitalbank.event.dto.DomainEvent;
import com.digitalbank.event.enums.EventType;
import com.digitalbank.notification.dto.NotificationResponse;
import com.digitalbank.notification.entity.Notification;

@Component
public class NotificationMapper {

    /** Texte affiché pour chaque événement ; les {clés} viennent des données de l'événement. */
    private record Template(String title, String message) {
    }

    private static final Map<EventType, Template> TEMPLATES = Map.ofEntries(
            Map.entry(EventType.CUSTOMER_REGISTERED, new Template("Bienvenue {name}",
                    "Votre dossier est en cours de vérification. Vous pourrez ouvrir un compte dès sa validation.")),
            Map.entry(EventType.KYC_VERIFIED, new Template("Identité vérifiée", "Vous pouvez maintenant ouvrir un compte.")),
            Map.entry(EventType.KYC_REJECTED, new Template("Dossier refusé", "Votre dossier n'a pas été validé. {comment}")),
            Map.entry(EventType.ACCOUNT_OPENED, new Template("Compte ouvert", "Votre compte {iban} est prêt.")),
            Map.entry(EventType.ACCOUNT_STATUS_CHANGED, new Template("Statut du compte modifié",
                    "Le compte {iban} est maintenant {status}.")),
            Map.entry(EventType.DEPOSIT_COMPLETED, new Template("Dépôt reçu", "+{amount} {currency} sur votre compte {iban}.")),
            Map.entry(EventType.WITHDRAWAL_COMPLETED, new Template("Retrait effectué",
                    "-{amount} {currency} sur votre compte {iban}.")),
            Map.entry(EventType.TRANSFER_SENT, new Template("Virement envoyé", "{amount} {currency} vers {to}.")),
            Map.entry(EventType.TRANSFER_RECEIVED, new Template("Virement reçu", "{amount} {currency} de {from}.")),
            Map.entry(EventType.TRANSFER_UNDER_REVIEW, new Template("Virement en vérification",
                    "Votre virement de {amount} {currency} est vérifié par nos équipes. Les fonds sont réservés.")),
            Map.entry(EventType.TRANSFER_REJECTED, new Template("Virement refusé",
                    "Votre virement de {amount} {currency} n'a pas été exécuté. Votre compte n'est pas débité.")),
            Map.entry(EventType.LOAN_APPLIED, new Template("Demande de prêt reçue",
                    "Votre demande de {amount} {currency} est à l'étude.")),
            Map.entry(EventType.LOAN_APPROVED, new Template("Prêt accordé", "{amount} {currency} ont été versés sur votre compte.")),
            Map.entry(EventType.LOAN_REJECTED, new Template("Prêt refusé",
                    "Votre demande {reference} n'a pas été acceptée. Le motif est indiqué dans l'espace Prêts.")),
            Map.entry(EventType.LOAN_INSTALLMENT_PAID, new Template("Échéance réglée",
                    "{amount} {currency} prélevés pour le prêt {reference}.")),
            Map.entry(EventType.LOAN_INSTALLMENT_OVERDUE, new Template("Échéance impayée",
                    "Solde insuffisant pour l'échéance de {amount} {currency} du prêt {reference}.")),
            Map.entry(EventType.LOAN_PAID_OFF, new Template("Prêt soldé", "Le prêt {reference} est entièrement remboursé.")),
            Map.entry(EventType.CARD_ISSUED, new Template("Nouvelle carte", "Votre carte se terminant par {last4} est active.")),
            Map.entry(EventType.CARD_STATUS_CHANGED, new Template("Statut de la carte modifié",
                    "La carte se terminant par {last4} est maintenant {status}.")),
            Map.entry(EventType.CARD_PAYMENT, new Template("Paiement par carte",
                    "{amount} {currency} chez {merchant}, carte {last4}.")));

    private static final Map<String, String> STATUS_LABELS = Map.of("ACTIVE", "actif", "FROZEN", "gelé",
            "CLOSED", "clôturé", "BLOCKED", "en opposition");

    public Notification toEntity(DomainEvent event) {
        Template template = TEMPLATES.get(event.type());
        return new Notification(event.userId(), event.type(), fill(template.title(), event.data(), 120),
                fill(template.message(), event.data(), 500));
    }

    public NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getMessage(), n.getReadAt() != null,
                n.getCreatedAt());
    }

    private static String fill(String template, Map<String, String> data, int maxLength) {
        String text = template;
        for (Map.Entry<String, String> entry : data.entrySet()) {
            String value = entry.getKey().equals("status")
                    ? STATUS_LABELS.getOrDefault(entry.getValue(), entry.getValue()) : entry.getValue();
            text = text.replace("{" + entry.getKey() + "}", value);
        }
        text = text.trim();
        return text.length() > maxLength ? text.substring(0, maxLength) : text;
    }
}
