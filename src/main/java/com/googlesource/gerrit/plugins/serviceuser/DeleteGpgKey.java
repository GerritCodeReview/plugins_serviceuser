// Copyright (C) 2026 The Android Open Source Project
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

import com.google.gerrit.extensions.common.Input;
import com.google.gerrit.extensions.restapi.Response;
import com.google.gerrit.extensions.restapi.RestApiException;
import com.google.gerrit.extensions.restapi.RestModifyView;
import com.google.gerrit.gpg.server.GpgKey;
import com.google.gerrit.server.util.OneOffRequestContext;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import com.googlesource.gerrit.plugins.serviceuser.email.ServiceUserOutgoingEmail;
import com.googlesource.gerrit.plugins.serviceuser.email.ServiceUserUpdatedEmailDecorator.Operation;
import java.io.IOException;
import org.bouncycastle.openpgp.PGPException;
import org.eclipse.jgit.errors.ConfigInvalidException;

@Singleton
class DeleteGpgKey implements RestModifyView<ServiceUserResource.GpgKeyResource, Input> {
  private final Provider<com.google.gerrit.gpg.server.DeleteGpgKey> deleteGpgKey;
  private final OneOffRequestContext oneOffRequestContext;
  private final ServiceUserOutgoingEmail.Factory outgoingEmailFactory;

  @Inject
  DeleteGpgKey(
      Provider<com.google.gerrit.gpg.server.DeleteGpgKey> deleteGpgKey,
      OneOffRequestContext oneOffRequestContext,
      ServiceUserOutgoingEmail.Factory outgoingEmailFactory) {
    this.deleteGpgKey = deleteGpgKey;
    this.oneOffRequestContext = oneOffRequestContext;
    this.outgoingEmailFactory = outgoingEmailFactory;
  }

  @Override
  public Response<?> apply(ServiceUserResource.GpgKeyResource rsrc, Input input)
      throws RestApiException, PGPException, IOException, ConfigInvalidException {
    GpgKey gpgKey = new GpgKey(rsrc.getUser(), rsrc.getKeyRing());
    Response<?> resp;
    try (var ctx = oneOffRequestContext.openAs(rsrc.getUser().getAccountId())) {
      resp = deleteGpgKey.get().apply(gpgKey, input);
    }
    if (resp.statusCode() == Response.none().statusCode()) {
      outgoingEmailFactory.create(rsrc, Operation.DELETE_GPG_KEY).send();
    }
    return resp;
  }
}
