import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class CallService {
private apiUrl = 'https://428ebacb02d9.ngrok-free.app/api/webhook';

  constructor(private http: HttpClient) {}

  // lancer un appel
  makeCall(to: string): Observable<any> {
    return this.http.post(`${this.apiUrl}/calls/start`, { to });
  }

  // raccrocher un appel
  endCall(callId: string): Observable<any> {
    return this.http.post(`${this.apiUrl}/calls/end`, { callId });
  }
}