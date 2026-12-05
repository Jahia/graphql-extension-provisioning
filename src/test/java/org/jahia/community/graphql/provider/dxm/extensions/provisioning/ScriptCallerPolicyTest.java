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

import org.junit.Test;

import javax.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.function.BiPredicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ScriptCallerPolicyTest {

    private static final String USER = "jdoe";
    private static final String PASSWORD = "Équipe d'été & co:2026";
    private static final BiPredicate<String, String> PASSWORDS =
            (name, password) -> USER.equals(name) && PASSWORD.equals(password);

    private static String basic(String user, String password) {
        return "Basic " + Base64.getEncoder().encodeToString((user + ":" + password).getBytes(StandardCharsets.UTF_8));
    }

    private static HttpServletRequest request(String sessionId, boolean sessionValid, String authorization) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestedSessionId()).thenReturn(sessionId);
        when(request.isRequestedSessionIdValid()).thenReturn(sessionValid);
        when(request.getHeader("Authorization")).thenReturn(authorization);
        return request;
    }

    @Test
    public void requestWithoutSessionIsAccepted() {
        assertThat(ScriptCallerPolicy.accepts(request(null, false, null), USER, false, PASSWORDS)).isTrue();
        assertThat(ScriptCallerPolicy.accepts(request("expired", false, null), USER, false, PASSWORDS)).isTrue();
    }

    @Test
    public void sessionRequestWithTheCallerCredentialsIsAccepted() {
        HttpServletRequest request = request("abc", true, basic(USER, PASSWORD));

        assertThat(ScriptCallerPolicy.accepts(request, USER, false, PASSWORDS)).isTrue();
    }

    @Test
    public void basicSchemeIsCaseInsensitive() {
        HttpServletRequest request = request("abc", true, basic(USER, PASSWORD).replace("Basic", "BASIC"));

        assertThat(ScriptCallerPolicy.accepts(request, USER, false, PASSWORDS)).isTrue();
    }

    @Test
    public void sessionRequestNeedsTheCallerOwnCredentials() {
        assertThat(ScriptCallerPolicy.accepts(request("abc", true, null), USER, false, PASSWORDS)).isFalse();
        assertThat(ScriptCallerPolicy.accepts(request("abc", true, basic(USER, "R&D <b>team</b>")), USER, false, PASSWORDS)).isFalse();
        assertThat(ScriptCallerPolicy.accepts(request("abc", true, basic("root", PASSWORD)), USER, false, PASSWORDS)).isFalse();
        assertThat(ScriptCallerPolicy.accepts(request("abc", true, "APIToken 0123456789"), USER, false, PASSWORDS)).isFalse();
        assertThat(ScriptCallerPolicy.accepts(request("abc", true, "Basic %%%"), USER, false, PASSWORDS)).isFalse();
        assertThat(ScriptCallerPolicy.accepts(request("abc", true, "Basic "
                + Base64.getEncoder().encodeToString(USER.getBytes(StandardCharsets.UTF_8))), USER, false, PASSWORDS)).isFalse();
    }

    @Test
    public void callWithoutHttpRequestIsRefused() {
        assertThat(ScriptCallerPolicy.accepts(null, USER, false, PASSWORDS)).isFalse();
    }

    @Test
    public void settingAcceptsSessionRequests() {
        assertThat(ScriptCallerPolicy.accepts(request("abc", true, null), USER, true, PASSWORDS)).isTrue();
        assertThat(ScriptCallerPolicy.accepts(null, USER, true, PASSWORDS)).isTrue();
    }
}
