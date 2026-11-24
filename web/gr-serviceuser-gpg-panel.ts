/**
 * @license
 * Copyright (C) 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import {customElement, property, query, state} from 'lit/decorators.js';
import {css, CSSResult, html, LitElement} from 'lit';
import {RestPluginApi} from '@gerritcodereview/typescript-api/rest';

export interface GpgKeyInfo {
  id?: string;
  fingerprint?: string;
  user_ids?: string[];
  key?: string;
  status?: string;
  problems?: string[];
}

@customElement('gr-serviceuser-gpg-panel')
export class GrServiceUserGpgPanel extends LitElement {
  @query('#addButton') addButton!: HTMLButtonElement;

  @query('#newKey') newKeyEditor!: HTMLTextAreaElement;

  @property()
  pluginRestApi!: RestPluginApi;

  @property({type: String})
  serviceUserId?: string;

  @property({type: Object})
  gpgKeys: {[id: string]: GpgKeyInfo} = {};

  @state() newKey = '';

  static override get styles() {
    return [
      window.Gerrit.styles.form as CSSResult,
      css`
        .fingerprintColumn {
          font-family: var(--monospace-font-family);
          font-size: var(--font-size-mono);
          word-break: break-all;
          min-width: 20em;
        }
        .statusColumn {
          width: 6em;
        }
        gr-autogrow-textarea {
          background-color: var(--view-background-color);
        }
      `,
    ];
  }

  override render() {
    const keys = Object.entries(this.gpgKeys);
    return html`
      <div class="gr-form-styles">
        <fieldset id="existing">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th class="fingerprintColumn">Fingerprint</th>
                <th>User IDs</th>
                <th class="statusColumn">Status</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              ${keys.map(([id, key]) => this.renderKey(id, key))}
            </tbody>
          </table>
        </fieldset>
        <fieldset>
          <section>
            <span class="title">New GPG key</span>
            <span class="value">
              <gr-autogrow-textarea
                id="newKey"
                autocomplete="off"
                placeholder="New GPG Key"
                .value=${this.newKey}
                @input=${(e: InputEvent) => {
                  this.newKey = (e.target as HTMLTextAreaElement).value ?? '';
                }}
              ></gr-autogrow-textarea>
            </span>
          </section>
          <gr-button
            id="addButton"
            link=""
            ?disabled=${!this.newKey.trim().length}
            @click=${() => this.handleAddKey()}
            >Add new GPG key</gr-button
          >
        </fieldset>
      </div>
    `;
  }

  private renderKey(id: string, key: GpgKeyInfo) {
    return html`<tr>
      <td>${id}</td>
      <td class="fingerprintColumn">${key.fingerprint ?? ''}</td>
      <td>${(key.user_ids ?? []).join(', ')}</td>
      <td class="statusColumn">${key.status ?? ''}</td>
      <td>
        <gr-button
          link=""
          @click=${() => this.handleDeleteKey(id)}
          >Delete</gr-button
        >
      </td>
    </tr>`;
  }

  loadData(pluginRestApi: RestPluginApi) {
    this.pluginRestApi = pluginRestApi;
    this.serviceUserId = this.baseURI.split('/').pop();
    return this.fetchKeys();
  }

  private fetchKeys() {
    return this.pluginRestApi
      .get<{[id: string]: GpgKeyInfo}>(
        `/a/config/server/serviceuser~serviceusers/${this.serviceUserId}/gpgkeys`
      )
      .then(keys => {
        this.gpgKeys = keys ?? {};
      });
  }

  private showError(message: string) {
    this.dispatchEvent(
      new CustomEvent('show-error', {
        detail: {message},
        composed: true,
        bubbles: true,
      })
    );
  }

  private handleAddKey() {
    this.addButton.disabled = true;
    this.newKeyEditor.disabled = true;
    return this.pluginRestApi
      .post<{[id: string]: GpgKeyInfo}>(
        `/a/config/server/serviceuser~serviceusers/${this.serviceUserId}/gpgkeys`,
        {add: [this.newKey.trim()], delete: []}
      )
      .then(result => {
        const added = result
          ? Object.values(result).some(k => k.fingerprint)
          : false;
        if (added) {
          this.newKey = '';
          return this.fetchKeys();
        }
        this.showError('Failed to add GPG key.');
        return undefined;
      })
      .catch(err => {
        this.showError(err);
      })
      .finally(() => {
        this.addButton.disabled = false;
        this.newKeyEditor.disabled = false;
      });
  }

  private handleDeleteKey(id: string) {
    this.pluginRestApi
      .post<{[id: string]: GpgKeyInfo}>(
        `/a/config/server/serviceuser~serviceusers/${this.serviceUserId}/gpgkeys`,
        {add: [], delete: [id]}
      )
      .then(() => this.fetchKeys())
      .catch(err => {
        this.showError(err);
      });
  }
}
