/*
 * Copyright (c) 2026 TODO
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Apache License, Version 2.0 which is available at
 * https://www.apache.org/licenses/LICENSE-2.0.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations
 * under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package org.eclipse.constructx.edc.api.xfsc_catalogue;

import org.eclipse.edc.http.spi.EdcHttpClient;
import org.eclipse.edc.iam.decentralizedclaims.spi.SecureTokenService;
import org.eclipse.edc.participantcontext.single.spi.SingleParticipantContextSupplier;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.runtime.metamodel.annotation.Setting;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.web.spi.WebService;
import org.eclipse.edc.web.spi.configuration.ApiContext;

@Extension(value="Xfsc-Extension")
public class XfscCatalogueApiExtension implements ServiceExtension {
    @Inject
    private WebService webService;
    @Inject
    private SecureTokenService secureTokenService;
    @Inject
    private SingleParticipantContextSupplier singleParticipantContextSupplier;
    @Inject
    private EdcHttpClient httpClient;

    @Setting(description = "Federated catalogue assets URL", key = "edc.catalogue.url.assets", required = true)
    private String catalogueAssetsUrl;
    
    @Override
    public void initialize(ServiceExtensionContext context) {
        Monitor monitor = context.getMonitor();
        webService.registerResource(ApiContext.MANAGEMENT, new XfscCatalogueApiController(monitor, secureTokenService, singleParticipantContextSupplier, httpClient, catalogueAssetsUrl));
        monitor.info("XFSC-CatalogueApiExtension Initialized.");
    }
}
