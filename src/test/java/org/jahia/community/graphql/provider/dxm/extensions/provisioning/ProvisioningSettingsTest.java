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

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

public class ProvisioningSettingsTest {

    private static ProvisioningSettings activate(Object value) {
        ProvisioningSettings settings = new ProvisioningSettings();
        settings.activate(value == null ? Collections.emptyMap()
                : Collections.singletonMap(ProvisioningSettings.ALLOW_SESSION_REQUESTS, value));
        return settings;
    }

    @Test
    public void sessionRequestsAreOffByDefault() {
        assertThat(activate(null).isAllowSessionRequests()).isFalse();
        assertThat(new ProvisioningSettings().isAllowSessionRequests()).isFalse();
        ProvisioningSettings settings = new ProvisioningSettings();
        settings.activate(null);
        assertThat(settings.isAllowSessionRequests()).isFalse();
    }

    @Test
    public void settingIsReadFromTheConfiguration() {
        assertThat(activate("true").isAllowSessionRequests()).isTrue();
        assertThat(activate(" TRUE ").isAllowSessionRequests()).isTrue();
        assertThat(activate(Boolean.TRUE).isAllowSessionRequests()).isTrue();
        assertThat(activate("false").isAllowSessionRequests()).isFalse();
        assertThat(activate("yes").isAllowSessionRequests()).isFalse();
    }
}
