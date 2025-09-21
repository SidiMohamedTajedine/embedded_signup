import { Component } from '@angular/core';
import { CallService } from '../call.service';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'jhi-call',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './call.component.html',
  styleUrl: './call.component.scss'
})
export class CallComponent {
callInProgress = false;
  callId: string | null = null;

  constructor(private callService: CallService) {}

  startCall() {
    this.callService.makeCall("22242287911").subscribe({
      next: (res) => {
        console.log("✅ Appel lancé", res);
        this.callId = res.callId; // récupère l'ID renvoyé par ton backend
        this.callInProgress = true;
      },
      error: (err) => console.error("❌ Erreur appel", err)
    });
  }

  endCall() {
    if (!this.callId) return;

    this.callService.endCall(this.callId).subscribe({
      next: () => {
        console.log("✅ Appel terminé");
        this.callInProgress = false;
        this.callId = null;
      },
      error: (err) => console.error("❌ Erreur fin appel", err)
    });
  }
}