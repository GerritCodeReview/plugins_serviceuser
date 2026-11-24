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

import com.google.gerrit.extensions.common.GpgKeyInfo;
import com.google.gerrit.extensions.restapi.AuthException;
import com.google.gerrit.extensions.restapi.ResourceNotFoundException;
import com.google.gerrit.extensions.restapi.Response;
import com.google.gerrit.extensions.restapi.RestReadView;
import com.google.gerrit.gpg.server.GpgKeys;
import com.google.gerrit.server.util.OneOffRequestContext;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import java.io.IOException;
import java.util.Map;
import org.bouncycastle.openpgp.PGPException;
import org.eclipse.jgit.errors.ConfigInvalidException;
import org.eclipse.jgit.errors.RepositoryNotFoundException;

@Singleton
class GetGpgKeys implements RestReadView<ServiceUserResource> {
  private final Provider<GpgKeys> gpgKeys;
  private final OneOffRequestContext oneOffRequestContext;

  @Inject
  GetGpgKeys(Provider<GpgKeys> gpgKeys, OneOffRequestContext oneOffRequestContext) {
    this.gpgKeys = gpgKeys;
    this.oneOffRequestContext = oneOffRequestContext;
  }

  @Override
  public Response<Response<Map<String, GpgKeyInfo>>> apply(ServiceUserResource rsrc)
      throws AuthException,
          RepositoryNotFoundException,
          IOException,
          ConfigInvalidException,
          ResourceNotFoundException,
          PGPException {
    try (var ctx = oneOffRequestContext.openAs(rsrc.getUser().getAccountId())) {
      return Response.ok(gpgKeys.get().list().apply(rsrc));
    }
  }
}
