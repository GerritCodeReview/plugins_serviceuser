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

import static com.google.common.truth.Truth.assertThat;

import com.google.gerrit.acceptance.LightweightPluginDaemonTest;
import com.google.gerrit.acceptance.TestPlugin;
import com.google.gerrit.acceptance.UseSsh;
import com.google.gerrit.entities.Account;
import com.google.gerrit.gpg.testing.TestKey;
import com.google.gerrit.gpg.testing.TestKeys;
import com.google.gerrit.server.ServerInitiated;
import com.google.gerrit.server.account.AccountResolver;
import com.google.gerrit.server.account.AccountsUpdate;
import com.google.gerrit.server.account.externalids.ExternalIdFactory;
import com.google.gerrit.testing.ConfigSuite;
import com.google.inject.Inject;
import com.google.inject.Provider;
import org.eclipse.jgit.lib.Config;
import org.junit.Before;
import org.junit.Test;

@UseSsh
@TestPlugin(
    name = "serviceuser",
    sysModule = "com.googlesource.gerrit.plugins.serviceuser.Module",
    sshModule = "com.googlesource.gerrit.plugins.serviceuser.SshModule",
    httpModule = "com.googlesource.gerrit.plugins.serviceuser.HttpModule")
public class GpgKeyIT extends LightweightPluginDaemonTest {

  /**
   * Enable signed push (and thereby a real {@link com.google.gerrit.gpg.PublicKeyStore}) for all
   * tests in this class.
   */
  @ConfigSuite.Default
  public static Config enableSignedPush() {
    Config cfg = new Config();
    cfg.setBoolean("receive", null, "enableSignedPush", true);
    return cfg;
  }

  private static final String SERVICEUSER_NAME = "testServiceuser";
  private static final String OWNER_GROUP_NAME = "testGroup";
  private static final String SERVICEUSER_BASE_URL = "/config/server/serviceuser~serviceusers/";

  /** Email matching the UID of {@link TestKeys#validKeyWithoutExpiration()}. */
  private static final String GPG_KEY_EMAIL = "test1@example.com";

  @Inject @ServerInitiated private Provider<AccountsUpdate> accountsUpdateProvider;
  @Inject private ExternalIdFactory externalIdFactory;
  @Inject private AccountResolver accountResolver;

  private Account.Id serviceUserId;

  @Before
  public void setUp() throws Exception {
    adminRestSession.put(SERVICEUSER_BASE_URL + SERVICEUSER_NAME).assertCreated();
    adminRestSession.put("/groups/" + OWNER_GROUP_NAME).assertCreated();

    PutOwner.Input ownerInput = new PutOwner.Input();
    ownerInput.group = OWNER_GROUP_NAME;
    adminRestSession
        .put(SERVICEUSER_BASE_URL + SERVICEUSER_NAME + "/owner", ownerInput)
        .assertCreated();

    serviceUserId = accountResolver.resolve(SERVICEUSER_NAME).asUnique().account().id();
    accountsUpdateProvider
        .get()
        .update(
            "Add GPG key email for service user test",
            serviceUserId,
            u -> u.addExternalId(externalIdFactory.createEmail(serviceUserId, GPG_KEY_EMAIL)));
  }

  @Test
  public void adminCanAddAndDeleteGpgKey() throws Exception {
    TestKey key = TestKeys.validKeyWithoutExpiration();

    // Add the key
    PostGpgKeysInput addInput = new PostGpgKeysInput();
    addInput.add = java.util.List.of(key.getPublicKeyArmored());
    adminRestSession
        .post(SERVICEUSER_BASE_URL + SERVICEUSER_NAME + "/gpgkeys", addInput)
        .assertOK();

    // List – key should appear
    var listResp = adminRestSession.get(SERVICEUSER_BASE_URL + SERVICEUSER_NAME + "/gpgkeys");
    listResp.assertOK();
    assertThat(listResp.getEntityContent()).contains(key.getKeyIdString());

    // Get single key
    adminRestSession
        .get(SERVICEUSER_BASE_URL + SERVICEUSER_NAME + "/gpgkeys/" + key.getKeyIdString())
        .assertOK();

    // Delete the key
    PostGpgKeysInput deleteInput = new PostGpgKeysInput();
    deleteInput.delete = java.util.List.of(key.getKeyIdString());
    adminRestSession
        .post(SERVICEUSER_BASE_URL + SERVICEUSER_NAME + "/gpgkeys", deleteInput)
        .assertOK();

    // List – key should be gone
    var afterDeleteResp =
        adminRestSession.get(SERVICEUSER_BASE_URL + SERVICEUSER_NAME + "/gpgkeys");
    afterDeleteResp.assertOK();
    assertThat(afterDeleteResp.getEntityContent()).doesNotContain(key.getKeyIdString());
  }

  @Test
  public void ownerCanAddAndDeleteGpgKey() throws Exception {
    var unused = adminRestSession.put("/groups/" + OWNER_GROUP_NAME + "/members/" + user.id());

    TestKey key = TestKeys.validKeyWithoutExpiration();

    PostGpgKeysInput addInput = new PostGpgKeysInput();
    addInput.add = java.util.List.of(key.getPublicKeyArmored());
    userRestSession.post(SERVICEUSER_BASE_URL + SERVICEUSER_NAME + "/gpgkeys", addInput).assertOK();

    PostGpgKeysInput deleteInput = new PostGpgKeysInput();
    deleteInput.delete = java.util.List.of(key.getKeyIdString());
    userRestSession
        .post(SERVICEUSER_BASE_URL + SERVICEUSER_NAME + "/gpgkeys", deleteInput)
        .assertOK();
  }

  @Test
  public void nonOwnerCannotAddGpgKey() throws Exception {
    // 'user' is not in the owner group → 404 (service user not accessible)
    TestKey key = TestKeys.validKeyWithoutExpiration();
    PostGpgKeysInput addInput = new PostGpgKeysInput();
    addInput.add = java.util.List.of(key.getPublicKeyArmored());
    userRestSession
        .post(SERVICEUSER_BASE_URL + SERVICEUSER_NAME + "/gpgkeys", addInput)
        .assertNotFound();
  }

  /**
   * Input for the gpgkeys POST endpoint. Mirrors {@link
   * com.google.gerrit.extensions.api.accounts.GpgKeysInput}.
   */
  static class PostGpgKeysInput {
    public java.util.List<String> add;
    public java.util.List<String> delete;
  }
}
