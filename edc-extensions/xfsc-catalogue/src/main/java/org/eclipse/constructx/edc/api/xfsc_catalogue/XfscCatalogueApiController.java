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

import static org.eclipse.edc.jwt.spi.JwtRegisteredClaimNames.AUDIENCE;
import static org.eclipse.edc.jwt.spi.JwtRegisteredClaimNames.ISSUER;
import static org.eclipse.edc.jwt.spi.JwtRegisteredClaimNames.JWT_ID;
import static org.eclipse.edc.jwt.spi.JwtRegisteredClaimNames.SUBJECT;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.eclipse.edc.http.spi.EdcHttpClient;
import org.eclipse.edc.iam.decentralizedclaims.spi.SecureTokenService;
import org.eclipse.edc.participantcontext.single.spi.SingleParticipantContextSupplier;
import org.eclipse.edc.participantcontext.spi.types.ParticipantContext;
import org.eclipse.edc.spi.EdcException;

import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;

import okhttp3.Request;

import org.eclipse.edc.spi.iam.TokenRepresentation;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.Result;

@Path("/xfsc/catalogue") 
public class XfscCatalogueApiController {
    private final Monitor monitor;
    private final SecureTokenService secureTokenService;
    private final SingleParticipantContextSupplier singleParticipantContextSupplier;
    private final EdcHttpClient httpClient;
    private final String catalogueAssetsUrl;

    public XfscCatalogueApiController(Monitor monitor, SecureTokenService secureTokenService, SingleParticipantContextSupplier singleParticipantContextSupplier, EdcHttpClient httpClient, String catalogueAssetsUrl) {
        this.monitor = monitor;
        this.secureTokenService = secureTokenService;
        this.singleParticipantContextSupplier = singleParticipantContextSupplier;
        this.httpClient = httpClient;
        this.catalogueAssetsUrl = catalogueAssetsUrl;
    }


    @POST
    public void postData() {
        //this.catalogueAssetsUrl = "http://fc-server:8081/assets";
        RequestBody body = RequestBody.create(
            "{}",
            MediaType.get("application/json")
        );

        TokenRepresentation token = getToken();
        // System.out.println(token.getToken());
        var request = new Request.Builder()
            .url(catalogueAssetsUrl)
            .addHeader("Authorization", "Bearer " + token.getToken())
            .post(body)
            .build();

        try (Response response = httpClient.execute(request)) {
            if (!response.isSuccessful()) {
                monitor.warning(String.format("HTTP call to the Federated-Catalogue has failed with status: %d", response.code()));
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private TokenRepresentation getToken() {
        var ownDid = singleParticipantContextSupplier.get().map(ParticipantContext::getIdentity).onFailure(f -> {
            var message = "This connector is not configured properly, cannot continue. Error is: %s".formatted(f.getFailureDetail());
            throw new EdcException(message);
        }).getContent();

        var claims = Map.<String, Object>of(
                JWT_ID, UUID.randomUUID().toString(),
                ISSUER, ownDid,
                SUBJECT, ownDid,
                AUDIENCE, "did:web:catalogue-did"
        );

        String scope = null;

        return singleParticipantContextSupplier.get().map(ParticipantContext::getParticipantContextId)
            .flatMap(result -> {
                if (result.succeeded()) {
                    return Result.success(result.getContent());
                } else {
                    return Result.failure(result.getFailureDetail());
                }
            })
            .compose(participantContextId -> secureTokenService.createToken(participantContextId, claims, scope))
            .orElseThrow(f -> new EdcException("Cannot get the participant context: " + f.getFailureDetail()));
    }

}
