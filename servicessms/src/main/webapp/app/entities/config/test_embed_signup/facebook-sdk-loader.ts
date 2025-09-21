export function loadFacebookSDK(appId: string): Promise<void> {
  return new Promise((resolve) => {
    (window as any).fbAsyncInit = function () {
      (window as any).FB.init({
        appId: appId,
        autoLogAppEvents: true,
        xfbml: true,
        version: 'v23.0',
      });
      resolve();
    };

    if (!document.getElementById('facebook-jssdk')) {
      const script = document.createElement('script');
      script.id = 'facebook-jssdk';
      script.async = true;
      script.defer = true;
      script.crossOrigin = 'anonymous';
      script.src = 'https://connect.facebook.net/en_US/sdk.js';
      document.body.appendChild(script);
    }
  });
}
