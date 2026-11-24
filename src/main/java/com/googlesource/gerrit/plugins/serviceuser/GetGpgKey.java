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
import com.google.gerrit.extensions.restapi.Response;
import com.google.gerrit.extensions.restapi.RestReadView;
import com.google.gerrit.gpg.server.GpgKey;
import com.google.gerrit.gpg.server.GpgKeys;
import com.google.gerrit.server.util.OneOffRequestContext;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import java.io.IOException;

@Singleton
class GetGpgKey implements RestReadView<ServiceUserResource.GpgKeyResource> {
  private final Provider<GpgKeys.Get> getGpgKey;
  private final OneOffRequestContext oneOffRequestContext;

  @Inject
  GetGpgKey(Provider<GpgKeys.Get> getGpgKey, OneOffRequestContext oneOffRequestContext) {
    this.getGpgKey = getGpgKey;
    this.oneOffRequestContext = oneOffRequestContext;
  }

  @Override
  public Response<GpgKeyInfo> apply(ServiceUserResource.GpgKeyResource rsrc) throws IOException {
    GpgKey gpgKey = new GpgKey(rsrc.getUser(), rsrc.getKeyRing());
    try (var ctx = oneOffRequestContext.openAs(rsrc.getUser().getAccountId())) {
      return getGpgKey.get().apply(gpgKey);
    }
  }
}
