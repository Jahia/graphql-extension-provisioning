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

import javax.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.function.BiPredicate;

/**
 * Decides whether a request may run {@code executeScript}.
 *
 * <p>A request is accepted when it does not belong to an existing HTTP session, or when it
 * carries the HTTP Basic credentials of the calling user. With
 * {@link ProvisioningSettings#ALLOW_SESSION_REQUESTS} enabled, every request that passed the
 * permission check is accepted.</p>
 */
final class ScriptCallerPolicy {

    private static final String AUTHORIZATION = "Authorization";
    private static final String BASIC_PREFIX = "basic ";

    private ScriptCallerPolicy() {
    }

    /**
     * @param request              the HTTP request of the GraphQL call, or {@code null} if there is none
     * @param userName             the name of the user the call runs as
     * @param allowSessionRequests the value of {@link ProvisioningSettings#ALLOW_SESSION_REQUESTS}
     * @param passwordCheck        verifies a user name and password pair
     * @return {@code true} if the script may run for this request
     */
    static boolean accepts(HttpServletRequest request, String userName, boolean allowSessionRequests,
                           BiPredicate<String, String> passwordCheck) {
        if (allowSessionRequests) {
            return true;
        }
        if (request == null) {
            return false;
        }
        if (request.getRequestedSessionId() == null || !request.isRequestedSessionIdValid()) {
            return true;
        }
        return hasCallerCredentials(request.getHeader(AUTHORIZATION), userName, passwordCheck);
    }

    private static boolean hasCallerCredentials(String authorization, String userName,
                                                BiPredicate<String, String> passwordCheck) {
        if (authorization == null || userName == null
                || !authorization.toLowerCase(Locale.ROOT).startsWith(BASIC_PREFIX)) {
            return false;
        }
        String decoded;
        try {
            decoded = new String(Base64.getDecoder().decode(authorization.substring(BASIC_PREFIX.length()).trim()),
                    StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return false;
        }
        int colon = decoded.indexOf(':');
        if (colon <= 0) {
            return false;
        }
        String name = decoded.substring(0, colon);
        String password = decoded.substring(colon + 1);
        return name.equals(userName) && passwordCheck.test(name, password);
    }
}
