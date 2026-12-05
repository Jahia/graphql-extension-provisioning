/**
 * executeScript runs for a request that carries the caller's HTTP Basic credentials, or that
 * belongs to no existing HTTP session. A request authenticated only by a session answers false.
 */
describe('GraphQL Extension Provisioning - caller credentials', () => {
    const query = 'mutation ($script: String!) { admin { jahia { provisioning { executeScript(script: $script) } } } }';
    const script = '- karafCommand: "log:log \'graphql-extension-provisioning caller test\'"';
    const rootAuth = () => ({user: 'root', pass: Cypress.env('SUPER_USER_PASSWORD')});

    const executeScript = (options: Partial<Cypress.RequestOptions> = {}) => cy.request({
        method: 'POST',
        url: '/modules/graphql',
        headers: {'Content-Type': 'application/json'},
        body: {query, variables: {script}},
        failOnStatusCode: false,
        ...options
    });

    afterEach(() => {
        cy.clearCookies();
    });

    it('answers false to a request authenticated only by the session', () => {
        cy.login();
        executeScript().then(res => {
            expect(res.status).to.eq(200);
            expect(res.body?.data?.admin?.jahia?.provisioning?.executeScript).to.eq(false);
        });
    });

    it('runs the script when the session request also carries the caller credentials', () => {
        cy.login();
        executeScript({auth: rootAuth()}).then(res => {
            expect(res.status).to.eq(200);
            expect(res.body?.errors ?? []).to.have.length(0);
            expect(res.body?.data?.admin?.jahia?.provisioning?.executeScript).to.eq(true);
        });
    });

    it('runs the script for a client without a session', () => {
        cy.clearCookies();
        executeScript({auth: rootAuth()}).then(res => {
            expect(res.status).to.eq(200);
            expect(res.body?.errors ?? []).to.have.length(0);
            expect(res.body?.data?.admin?.jahia?.provisioning?.executeScript).to.eq(true);
        });
    });
});
