import { Component, input } from '@angular/core';
import { RouterModule } from '@angular/router';

import SharedModule from 'app/shared/shared.module';
import { DurationPipe, FormatMediumDatetimePipe, FormatMediumDatePipe } from 'app/shared/date';
import { IExtendedUser } from '../extended-user.model';

@Component({
  standalone: true,
  selector: 'jhi-extended-user-detail',
  templateUrl: './extended-user-detail.component.html',
  imports: [SharedModule, RouterModule, DurationPipe, FormatMediumDatetimePipe, FormatMediumDatePipe],
})
export class ExtendedUserDetailComponent {
  extendedUser = input<IExtendedUser | null>(null);

  previousState(): void {
    window.history.back();
  }
}
