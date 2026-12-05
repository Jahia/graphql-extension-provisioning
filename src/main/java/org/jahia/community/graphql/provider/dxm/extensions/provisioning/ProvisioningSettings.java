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

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Modified;

import java.util.Collections;
import java.util.Map;

/**
 * Settings of the provisioning mutation, read from
 * {@code karaf/etc/org.jahia.community.graphql.provisioning.cfg}.
 */
@Component(service = ProvisioningSettings.class, immediate = true, configurationPid = ProvisioningSettings.PID)
public class ProvisioningSettings {

    static final String PID = "org.jahia.community.graphql.provisioning";

    /**
     * When {@code true}, {@code executeScript} also answers requests authenticated only by an
     * existing HTTP session. Defaults to {@code false}.
     */
    static final String ALLOW_SESSION_REQUESTS = "allowSessionRequests";

    private volatile boolean allowSessionRequests;

    @Activate
    @Modified
    void activate(Map<String, ?> properties) {
        Map<String, ?> props = properties != null ? properties : Collections.emptyMap();
        Object value = props.get(ALLOW_SESSION_REQUESTS);
        allowSessionRequests = value != null && Boolean.parseBoolean(value.toString().trim());
    }

    public boolean isAllowSessionRequests() {
        return allowSessionRequests;
    }
}
