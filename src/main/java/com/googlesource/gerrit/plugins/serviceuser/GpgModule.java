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

import static com.googlesource.gerrit.plugins.serviceuser.ServiceUserResource.SERVICE_USER_GPG_KEY_KIND;
import static com.googlesource.gerrit.plugins.serviceuser.ServiceUserResource.SERVICE_USER_KIND;

import com.google.gerrit.extensions.registration.DynamicMap;
import com.google.gerrit.extensions.restapi.RestApiModule;

class GpgModule extends RestApiModule {
  @Override
  protected void configure() {
    DynamicMap.mapOf(binder(), SERVICE_USER_GPG_KEY_KIND);
    child(SERVICE_USER_KIND, "gpgkeys").to(GpgKeysCollection.class);
    get(SERVICE_USER_GPG_KEY_KIND).to(GetGpgKey.class);
    post(SERVICE_USER_KIND, "gpgkeys").to(PostGpgKeys.class);
    delete(SERVICE_USER_GPG_KEY_KIND).to(DeleteGpgKey.class);
  }
}
