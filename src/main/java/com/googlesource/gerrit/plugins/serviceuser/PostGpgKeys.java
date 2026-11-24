// Copyright (C) 2025 The Android Open Source Project
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
// http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.googlesource.gerrit.plugins.serviceuser;

import com.google.gerrit.extensions.api.accounts.GpgKeysInput;
import com.google.gerrit.extensions.common.GpgKeyInfo;
import com.google.gerrit.extensions.restapi.Response;
import com.google.gerrit.extensions.restapi.RestApiException;
import com.google.gerrit.extensions.restapi.RestModifyView;
import com.google.gerrit.server.account.AccountResource;
import com.google.gerrit.server.util.OneOffRequestContext;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.googlesource.gerrit.plugins.serviceuser.email.ServiceUserOutgoingEmail;
import com.googlesource.gerrit.plugins.serviceuser.email.ServiceUserUpdatedEmailDecorator.Operation;
import java.io.IOException;
import java.util.Map;
import org.bouncycastle.openpgp.PGPException;
import org.eclipse.jgit.errors.ConfigInvalidException;

@Singleton
class PostGpgKeys implements RestModifyView<ServiceUserResource, GpgKeysInput> {
  private final com.google.gerrit.gpg.server.PostGpgKeys postGpgKeys;
  private final OneOffRequestContext oneOffRequestContext;
  private final ServiceUserOutgoingEmail.Factory outgoingEmailFactory;

  @Inject
  PostGpgKeys(
      com.google.gerrit.gpg.server.PostGpgKeys postGpgKeys,
      OneOffRequestContext oneOffRequestContext,
      ServiceUserOutgoingEmail.Factory outgoingEmailFactory) {
    this.postGpgKeys = postGpgKeys;
    this.oneOffRequestContext = oneOffRequestContext;
    this.outgoingEmailFactory = outgoingEmailFactory;
  }

  @Override
  public Response<Map<String, GpgKeyInfo>> apply(ServiceUserResource rsrc, GpgKeysInput input)
      throws RestApiException, PGPException, IOException, ConfigInvalidException {
    AccountResource accountResource = new AccountResource(rsrc.getUser());
    Map<String, GpgKeyInfo> result;
    try (var ctx = oneOffRequestContext.openAs(rsrc.getUser().getAccountId())) {
      result = postGpgKeys.apply(accountResource, input).value();
    }
    sendNotifications(rsrc, result);
    return Response.ok(result);
  }

  private void sendNotifications(ServiceUserResource rsrc, Map<String, GpgKeyInfo> result) {
    boolean added = false;
    boolean deleted = false;
    for (GpgKeyInfo key : result.values()) {
      if (key.fingerprint == null || key.fingerprint.isBlank()) {
        deleted = true;
      } else {
        added = true;
      }
      if (added && deleted) {
        break;
      }
    }
    if (added) {
      outgoingEmailFactory.create(rsrc, Operation.ADD_GPG_KEY).send();
    }
    if (deleted) {
      outgoingEmailFactory.create(rsrc, Operation.DELETE_GPG_KEY).send();
    }
  }
}
