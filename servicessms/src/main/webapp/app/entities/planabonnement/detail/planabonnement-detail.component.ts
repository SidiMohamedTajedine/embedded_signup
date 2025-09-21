import { Component, input } from '@angular/core';
import { RouterModule } from '@angular/router';

import SharedModule from 'app/shared/shared.module';
import { DurationPipe, FormatMediumDatetimePipe, FormatMediumDatePipe } from 'app/shared/date';
import { IPlanabonnement } from '../planabonnement.model';

@Component({
  standalone: true,
  selector: 'jhi-planabonnement-detail',
  templateUrl: './planabonnement-detail.component.html',
  imports: [SharedModule, RouterModule, DurationPipe, FormatMediumDatetimePipe, FormatMediumDatePipe],
})
export class PlanabonnementDetailComponent {
  planabonnement = input<IPlanabonnement | null>(null);

  previousState(): void {
    window.history.back();
  }
}
