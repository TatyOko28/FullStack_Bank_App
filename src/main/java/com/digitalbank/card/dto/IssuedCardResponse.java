package com.digitalbank.card.dto;

/** Seule réponse contenant le numéro complet et le cryptogramme : ils ne sont affichés qu'à l'émission. */
public record IssuedCardResponse(CardResponse card, String number, String cvv) {

    @Override
    public String toString() {
        return "IssuedCardResponse[card=" + card + "]";
    }
}
