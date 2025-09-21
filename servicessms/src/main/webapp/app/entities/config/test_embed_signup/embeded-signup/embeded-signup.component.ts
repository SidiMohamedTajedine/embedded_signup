import { Component, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

declare global {
  interface Window {
    fbAsyncInit: () => void;
  }

  interface FBAuthResponse {
    code?: string;
  }

  interface FBLoginResponse {
    authResponse?: FBAuthResponse;
  }

  const FB: any;
}

@Component({
  selector: 'jhi-embeded-signup',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './embeded-signup.component.html',
  styleUrl: './embeded-signup.component.scss'
})
export class EmbededSignupComponent implements OnDestroy {

  private readonly appId = '2645300142336839';
  private readonly appSecret = 'b1d928db35707fc7c94160528a24bf5e'; // ⚠️ à sécuriser côté serveur
  private readonly redirectUri = 'https://813c1ddd48ec.ngrok-free.app/'; // doit correspondre à Meta
  private readonly graphApiVersion = 'v23.0';
  private readonly configurationId = '2904907019659954';
  private readonly featureType = 'v3';

  constructor() {
    this.loadFacebookSDK();
    this.initMessageListener();
  }

  private loadFacebookSDK(): void {
    window.fbAsyncInit = () => {
      FB.init({
        appId: this.appId,
        autoLogAppEvents: true,
        xfbml: true,
        version: this.graphApiVersion
      });
    };

    ((d, s, id) => {
      const fjs = d.getElementsByTagName(s)[0];
      if (d.getElementById(id)) { return; }
      const js = d.createElement(s) as HTMLScriptElement;
      js.id = id;
      js.src = 'https://connect.facebook.net/en_US/sdk.js';
      fjs.parentNode?.insertBefore(js, fjs);
    })(document, 'script', 'facebook-jssdk');
  }

  private initMessageListener(): void {
    window.addEventListener('message', (event: MessageEvent) => {
      if (!event.origin.endsWith('facebook.com')) return;
      try {
        const data = JSON.parse(event.data as string);
        if (data.type === 'WA_EMBEDDED_SIGNUP') {
          console.log('message event: ', data);
        }
      } catch {
        console.log('message event: ', event.data);
      }
    });
  }

  private async exchangeCodeAndProcess(code: string) {
    try {
      // 1️⃣ Échanger code contre access_token
      const tokenRes = await fetch(
        `https://graph.facebook.com/${this.graphApiVersion}/oauth/access_token?client_id=${this.appId}&client_secret=${this.appSecret}&redirect_uri=${encodeURIComponent(this.redirectUri)}&code=${code}`
      );
      const tokenData = await tokenRes.json();
      console.log("Access Token:", tokenData);

      if (!tokenData.access_token) {
        console.error("Impossible d'obtenir le token", tokenData);
        return;
      }

      // 2️⃣ Obtenir le WABA ID
      const wabaRes = await fetch(
        `https://graph.facebook.com/${this.graphApiVersion}/me?fields=whatsapp_business_accounts{id,name}&access_token=${tokenData.access_token}`
      );
      const wabaData = await wabaRes.json();
      console.log("WABA Data:", wabaData);

      const wabaId = wabaData.whatsapp_business_accounts?.[0]?.id;
      if (!wabaId) {
        console.error("Aucun WABA trouvé");
        return;
      }

      // 3️⃣ Obtenir le Phone Number ID
      const phoneRes = await fetch(
        `https://graph.facebook.com/${this.graphApiVersion}/${wabaId}/phone_numbers?access_token=${tokenData.access_token}`
      );
      const phoneData = await phoneRes.json();
      console.log("Phone Data:", phoneData);

      if (phoneData.data && phoneData.data.length > 0) {
        // ✅ Numéro déjà lié
        const phoneId = phoneData.data[0].id;
        console.log("Numéro déjà lié. Phone Number ID:", phoneId);
        await this.showQRCode(phoneId, tokenData.access_token);
      } else {
        console.log("Nouveau numéro détecté.");
      }
    } catch (err) {
      console.error("Erreur:", err);
    }
  }

  private async showQRCode(phoneNumberId: string, accessToken: string) {
    const qrRes = await fetch(
      `https://graph.facebook.com/${this.graphApiVersion}/${phoneNumberId}/generate_qr_image?prefilled_message=Hello&access_token=${accessToken}`
    );
    const qrData = await qrRes.json();
    console.log("QR Code Data:", qrData);
  }

  private fbLoginCallback = (response: FBLoginResponse) => {
    if (response.authResponse?.code) {
      console.log('Code reçu:', response.authResponse.code);
      this.exchangeCodeAndProcess(response.authResponse.code);
    } else {
      console.log('Pas de code reçu:', response);
    }
  };

  public launchWhatsAppSignup(): void {
    FB.login(this.fbLoginCallback, {
      config_id: this.configurationId,
      response_type: 'code',
      override_default_response_type: true,
      extras: {
        setup: {},
        featureType: this.featureType,
        sessionInfoVersion: '3',
      }
    });
  }

  ngOnDestroy(): void {
    window.removeEventListener('message', () => {});
  }
}
