// Copyright (C) 2013 The Android Open Source Project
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

import static com.google.gerrit.server.config.ConfigResource.CONFIG_KIND;
import static com.googlesource.gerrit.plugins.serviceuser.ServiceUserResource.SERVICE_USER_KIND;
import static com.googlesource.gerrit.plugins.serviceuser.ServiceUserResource.SERVICE_USER_SSH_KEY_KIND;
import static com.googlesource.gerrit.plugins.serviceuser.ServiceUserResource.SERVICE_USER_TOKEN_KIND;

import com.google.gerrit.extensions.annotations.Exports;
import com.google.gerrit.extensions.annotations.PluginName;
import com.google.gerrit.extensions.config.CapabilityDefinition;
import com.google.gerrit.extensions.events.GitReferenceUpdatedListener;
import com.google.gerrit.extensions.registration.DynamicMap;
import com.google.gerrit.extensions.registration.DynamicSet;
import com.google.gerrit.extensions.restapi.RestApiModule;
import com.google.gerrit.extensions.webui.TopMenu;
import com.google.gerrit.server.config.GerritServerConfig;
import com.google.gerrit.server.events.EventListener;
import com.google.gerrit.server.git.meta.VersionedConfigFile;
import com.google.gerrit.server.git.validators.CommitValidationListener;
import com.google.inject.AbstractModule;
import com.google.inject.Inject;
import com.google.inject.Provides;
import com.google.inject.assistedinject.FactoryModuleBuilder;
import com.googlesource.gerrit.plugins.serviceuser.email.ServiceUserEmailModule;
import org.eclipse.jgit.lib.Config;

class Module extends AbstractModule {
  private final boolean enableSignedPush;
  private final boolean editGpgKeys;

  @Inject
  Module(@GerritServerConfig Config cfg) {
    this.enableSignedPush = cfg.getBoolean("receive", null, "enableSignedPush", false);
    this.editGpgKeys = cfg.getBoolean("gerrit", null, "editGpgKeys", true);
  }

  @Override
  protected void configure() {
    bind(CapabilityDefinition.class)
        .annotatedWith(Exports.named(CreateServiceUserCapability.ID))
        .to(CreateServiceUserCapability.class);
    DynamicSet.bind(binder(), TopMenu.class).to(ServiceUserTopMenu.class);
    DynamicSet.bind(binder(), GitReferenceUpdatedListener.class).to(RefUpdateListener.class);
    DynamicSet.bind(binder(), CommitValidationListener.class).to(ValidateServiceUserCommits.class);
    DynamicSet.bind(binder(), EventListener.class).to(CacheInvalidator.class);
    install(new FactoryModuleBuilder().build(CreateServiceUserNotes.Factory.class));
    install(
        new RestApiModule() {
          @Override
          protected void configure() {
            DynamicMap.mapOf(binder(), SERVICE_USER_KIND);
            DynamicMap.mapOf(binder(), SERVICE_USER_SSH_KEY_KIND);
            DynamicMap.mapOf(binder(), SERVICE_USER_TOKEN_KIND);
            bind(ServiceUserCollection.class);
            child(CONFIG_KIND, "serviceusers").to(ServiceUserCollection.class);
            create(SERVICE_USER_KIND).to(CreateServiceUser.class);
            get(SERVICE_USER_KIND).to(GetServiceUser.class);
            get(CONFIG_KIND, "config").to(GetConfig.class);
            put(CONFIG_KIND, "config").to(PutConfig.class);
            child(SERVICE_USER_KIND, "sshkeys").to(SshKeys.class);
            get(SERVICE_USER_SSH_KEY_KIND).to(GetSshKey.class);
            post(SERVICE_USER_KIND, "sshkeys").to(AddSshKey.class);
            delete(SERVICE_USER_SSH_KEY_KIND).to(DeleteSshKey.class);
            get(SERVICE_USER_KIND, "name").to(GetName.class);
            put(SERVICE_USER_KIND, "name").to(PutName.class);
            delete(SERVICE_USER_KIND, "name").to(PutName.class);
            get(SERVICE_USER_KIND, "email").to(GetEmail.class);
            put(SERVICE_USER_KIND, "email").to(PutEmail.class);
            delete(SERVICE_USER_KIND, "email").to(PutEmail.class);
            child(SERVICE_USER_KIND, "tokens").to(AuthTokens.class);
            create(SERVICE_USER_TOKEN_KIND).to(CreateToken.class);
            delete(SERVICE_USER_TOKEN_KIND).to(DeleteToken.class);
            get(SERVICE_USER_KIND, "active").to(GetActive.class);
            put(SERVICE_USER_KIND, "active").to(PutActive.class);
            delete(SERVICE_USER_KIND, "active").to(DeleteActive.class);
            get(SERVICE_USER_KIND, "owner").to(GetOwner.class);
            put(SERVICE_USER_KIND, "owner").to(PutOwner.class);
            delete(SERVICE_USER_KIND, "owner").to(PutOwner.class);
          }
        });
    if (enableSignedPush && editGpgKeys) {
      install(new GpgModule());
    }
    install(new HttpModule());
    install(StorageCache.module());
    install(new ServiceUserEmailModule());
  }

  @Provides
  VersionedConfigFile createProjectLevelConfig(@PluginName String pluginName) {
    return new VersionedConfigFile(pluginName + ".db");
  }
}
