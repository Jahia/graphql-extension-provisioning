/*
 * MIT License
 *
 * Copyright (c) 2026 - present Florent BOURASSÉ
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package org.jahia.community.graphql.provider.dxm.extensions.provisioning;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import graphql.GraphQLContext;
import graphql.schema.DataFetchingEnvironment;
import org.jahia.osgi.BundleUtils;
import org.jahia.services.provisioning.ProvisioningManager;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.slf4j.LoggerFactory;

import javax.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link ProvisioningAdminMutation#executeScript(String, DataFetchingEnvironment)} with the HTTP
 * request of the call.
 */
public class ProvisioningMutationCallerTest {

    private static final String SCRIPT = "- installBundle: \"mvn:org.jahia.modules/article/3.2.0\"";
    private static final String USER = "jdoe";
    private static final String PASSWORD = "Q&A \"staging\" <u";

    private ProvisioningManager manager;
    private Logger mutationLogger;
    private ListAppender<ILoggingEvent> appender;

    /** Resolves a fixed caller and password, without a JCR session. */
    private static final class TestMutation extends ProvisioningAdminMutation {
        @Override
        protected String currentUserName() {
            return USER;
        }

        @Override
        protected boolean verifyPassword(String userName, String password) {
            return USER.equals(userName) && PASSWORD.equals(password);
        }
    }

    @Before
    public void setUp() {
        manager = mock(ProvisioningManager.class);
        mutationLogger = (Logger) LoggerFactory.getLogger(ProvisioningAdminMutation.class);
        appender = new ListAppender<>();
        appender.start();
        mutationLogger.addAppender(appender);
    }

    @After
    public void tearDown() {
        mutationLogger.detachAppender(appender);
    }

    private static DataFetchingEnvironment environment(HttpServletRequest request) {
        DataFetchingEnvironment environment = mock(DataFetchingEnvironment.class);
        GraphQLContext context = GraphQLContext.newContext().of(HttpServletRequest.class, request).build();
        when(environment.getGraphQlContext()).thenReturn(context);
        return environment;
    }

    private static HttpServletRequest sessionRequest(String authorization) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenReturn("abc");
        when(request.isRequestedSessionIdValid()).thenReturn(true);
        when(request.getHeader("Authorization")).thenReturn(authorization);
        return request;
    }

    private static HttpServletRequest requestWithoutSession() {
        return mock(HttpServletRequest.class);
    }

    private Boolean run(DataFetchingEnvironment environment, ProvisioningSettings settings) {
        try (MockedStatic<BundleUtils> bundleUtils = mockStatic(BundleUtils.class)) {
            bundleUtils.when(() -> BundleUtils.getOsgiService(ProvisioningManager.class, null)).thenReturn(manager);
            bundleUtils.when(() -> BundleUtils.getOsgiService(ProvisioningSettings.class, null)).thenReturn(settings);
            return new TestMutation().executeScript(SCRIPT, environment);
        }
    }

    private boolean hasAuditLine(String outcome) {
        return appender.list.stream()
                .filter(event -> event.getLevel() == Level.INFO)
                .anyMatch(event -> event.getFormattedMessage().startsWith("[audit] executeScript outcome=" + outcome + " user=" + USER));
    }

    @Test
    public void clientWithoutSessionRunsTheScript() throws Exception {
        Boolean result = run(environment(requestWithoutSession()), null);

        assertThat(result).isTrue();
        verify(manager).executeScript(SCRIPT, "yaml");
        assertThat(hasAuditLine("SUCCESS")).isTrue();
    }

    @Test
    public void sessionRequestWithCallerCredentialsRunsTheScript() throws Exception {
        String authorization = "Basic " + Base64.getEncoder()
                .encodeToString((USER + ":" + PASSWORD).getBytes(StandardCharsets.UTF_8));

        Boolean result = run(environment(sessionRequest(authorization)), null);

        assertThat(result).isTrue();
        verify(manager).executeScript(SCRIPT, "yaml");
    }

    @Test
    public void sessionOnlyRequestReturnsFalseWithoutRunningTheScript() throws Exception {
        Boolean result = run(environment(sessionRequest(null)), null);

        assertThat(result).isFalse();
        verify(manager, never()).executeScript(anyString(), anyString());
        assertThat(hasAuditLine("REFUSED")).isTrue();
        assertThat(appender.list).anyMatch(event -> event.getLevel() == Level.WARN
                && event.getFormattedMessage().contains("allowSessionRequests=true"));
    }

    @Test
    public void sessionOnlyRequestRunsTheScriptWhenTheSettingIsOn() throws Exception {
        ProvisioningSettings settings = new ProvisioningSettings();
        settings.activate(java.util.Collections.singletonMap(ProvisioningSettings.ALLOW_SESSION_REQUESTS, "true"));

        Boolean result = run(environment(sessionRequest(null)), settings);

        assertThat(result).isTrue();
        verify(manager).executeScript(SCRIPT, "yaml");
    }

    @Test
    public void callWithoutEnvironmentReturnsFalse() throws Exception {
        Boolean result = run(null, null);

        assertThat(result).isFalse();
        verify(manager, never()).executeScript(anyString(), anyString());
    }
}
