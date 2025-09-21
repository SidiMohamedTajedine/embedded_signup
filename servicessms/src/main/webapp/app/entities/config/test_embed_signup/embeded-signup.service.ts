import { Injectable } from '@angular/core';


@Injectable({
  providedIn: 'root'
})
export class EmbededSignupService {

    private configId = '2904907019659954'; // depuis Meta


  constructor() { }
  openAuthWindow(): Promise<string> {
    return new Promise((resolve, reject) => {
      const width = 600, height = 700;
      const left = (window.innerWidth - width) / 2;
      const top = (window.innerHeight - height) / 2;
      
      const authWindow = window.open(
        'http://localhost:9000/embeded-signup/auth/init',
        'WhatsAppAuth',
        `width=${width},height=${height},top=${top},left=${left}`
      );

      const messageListener = (event: MessageEvent) => {
        if (event.origin !== 'http://localhost:4200') return;
        
        if (event.data.event === 'whatsapp-auth') {
          if (event.data.status === 'success') {
            resolve(event.data.accessToken);
          } else {
            reject('Authentication failed');
          }
          authWindow?.close();
          window.removeEventListener('message', messageListener);
        }
      };

      window.addEventListener('message', messageListener);
    });
  }

   public launchOnboarding(): void {
    const FB = (window as any).FB;
    if (!FB) {
      console.error('❌ Facebook SDK non chargé');
      return;
    }
    FB.login((response: any) => {
      if (response.authResponse) {
        // Ici on envoie au backend pour stocker le token + infos WABA
        console.log('Auth Response', response);
      } else {
        console.error('Login failed', response);
      }
    }, {
      config_id: this.configId,
      response_type: 'code',
      override_default_response_type: true,
      extras: {
        setup: {},
        featureType: 'WHATSAPP_ONBOARDING', // important pour coexistence
        sessionInfoVersion: '3'
      }
    });
  }
}
