package com.digitalbank.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.digitalbank.support.AbstractIntegrationTest;

/** Parcours réels dans un navigateur : mvn verify -Pe2e */
@Tag("e2e")
class DashboardE2EIT extends AbstractIntegrationTest {

    @Test
    void aCustomerSendsMoneyFromTheDashboard() {
        TestCustomer alice = customer("250.00");
        TestCustomer bob = customer("0");
        inBrowser(page -> {
            signIn(page, alice.email());
            page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Virement")).click();
            page.getByLabel("IBAN du bénéficiaire").fill(bob.iban());
            page.getByLabel("Montant").fill("50");
            page.getByLabel("Motif").fill("Restaurant");
            page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Envoyer le virement")).click();
            assertThat(page.getByRole(AriaRole.STATUS)).containsText("Virement envoyé");
            page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Mes comptes")).click();
            assertThat(page.getByRole(AriaRole.TABLE)).containsText("Restaurant");
            // Un rechargement sur une route Angular doit renvoyer la même page, session conservée.
            page.reload();
            assertThat(page).hasURL(java.util.regex.Pattern.compile(".*/app/accueil$"));
            assertThat(page.getByRole(AriaRole.TABLE)).containsText("Restaurant");
        });
        org.assertj.core.api.Assertions.assertThat(balance(bob)).isEqualByComparingTo("50");
    }

    @Test
    void anAdministratorVerifiesACustomer() {
        String email = uniqueEmail();
        anonymous().body(registration(email)).post("/api/v1/auth/register").then().statusCode(201);
        inBrowser(page -> {
            signIn(page, "admin@test.local");
            page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Clients")).click();
            var row = page.getByRole(AriaRole.ROW).filter(new com.microsoft.playwright.Locator.FilterOptions().setHasText(email));
            row.getByRole(AriaRole.BUTTON, new com.microsoft.playwright.Locator.GetByRoleOptions().setName("Valider")).click();
            assertThat(page.getByRole(AriaRole.STATUS)).containsText("Identité validée");
        });
    }

    private void signIn(Page page, String email) {
        page.navigate("http://localhost:" + port + "/");
        page.getByLabel("Adresse e-mail").fill(email);
        page.getByLabel("Mot de passe").fill(PASSWORD);
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Se connecter")).click();
        page.waitForURL(java.util.regex.Pattern.compile(".*/(app|admin)/.*"));
    }

    private void inBrowser(java.util.function.Consumer<Page> scenario) {
        try (Playwright playwright = Playwright.create(); Browser browser = playwright.chromium().launch();
             BrowserContext context = browser.newContext(new Browser.NewContextOptions().setLocale("fr-FR"))) {
            scenario.accept(context.newPage());
        }
    }
}
