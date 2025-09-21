import { SafeHtml } from '@angular/platform-browser';

export interface Button {
  type: string;
  text: string;
}

export interface Component {
  type: string;
  text?: string;
  format?: string;
  buttons?: Button[];
  example?: {
    body_text?: string[][];
  };
}

export interface Template {
  name: string;
  language: string;
  category: string;
  components: Component[];
}
export interface ButtonPayload {
  type: string;
  text: string;
  url?: string;
  phoneNumber?: string;
}

export interface ComponentPayload {
  type: string;
  format?: string;
  text?: string;
  mediaUrl?: string; // dataURL image/video
  documentName?: string;
  buttons?: ButtonPayload[];
  safeText: SafeHtml;
}

export interface TemplatePayload {
  name: string;
  language: string;
  category: string;
  components: ComponentPayload[];
}
