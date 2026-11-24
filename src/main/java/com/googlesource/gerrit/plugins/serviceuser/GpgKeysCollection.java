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

import com.google.gerrit.extensions.registration.DynamicMap;
import com.google.gerrit.extensions.restapi.ChildCollection;
import com.google.gerrit.extensions.restapi.IdString;
import com.google.gerrit.extensions.restapi.ResourceNotFoundException;
import com.google.gerrit.extensions.restapi.RestView;
import com.google.gerrit.gpg.server.GpgKeys;
import com.google.gerrit.server.util.OneOffRequestContext;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import java.io.IOException;
import org.bouncycastle.openpgp.PGPException;
import org.eclipse.jgit.errors.ConfigInvalidException;

@Singleton
class GpgKeysCollection
    implements ChildCollection<ServiceUserResource, ServiceUserResource.GpgKeyResource> {
  private final DynamicMap<RestView<ServiceUserResource.GpgKeyResource>> views;
  private final Provider<GpgKeys> gpgKeys;
  private final Provider<GetGpgKeys> list;
  private final OneOffRequestContext oneOffRequestContext;

  @Inject
  GpgKeysCollection(
      DynamicMap<RestView<ServiceUserResource.GpgKeyResource>> views,
      Provider<GpgKeys> gpgKeys,
      Provider<GetGpgKeys> list,
      OneOffRequestContext oneOffRequestContext) {
    this.views = views;
    this.gpgKeys = gpgKeys;
    this.list = list;
    this.oneOffRequestContext = oneOffRequestContext;
  }

  @Override
  public RestView<ServiceUserResource> list() {
    return list.get();
  }

  @Override
  public ServiceUserResource.GpgKeyResource parse(ServiceUserResource parent, IdString id)
      throws ResourceNotFoundException, PGPException, IOException, ConfigInvalidException {
    try (var ctx = oneOffRequestContext.openAs(parent.getUser().getAccountId())) {
      return new ServiceUserResource.GpgKeyResource(gpgKeys.get().parse(parent, id));
    }
  }

  @Override
  public DynamicMap<RestView<ServiceUserResource.GpgKeyResource>> views() {
    return views;
  }
}
