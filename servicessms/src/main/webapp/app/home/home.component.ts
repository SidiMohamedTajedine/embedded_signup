import { Component, inject, signal, OnInit, OnDestroy } from '@angular/core';

import { Router, RouterModule } from '@angular/router';
import { Subject } from 'rxjs';
import { takeUntil } from 'rxjs/operators';
import NavbarItem from './navbar-item.model'; // Importer depuis un chemin relatif
import SharedModule from 'app/shared/shared.module';
import { AccountService } from 'app/core/auth/account.service';
import { Account } from 'app/core/auth/account.model';
import { MegaMenuItem } from 'primeng/api';
//import { MegaMenu } from 'primeng/megamenu';
import { MenuModule } from 'primeng/menu';
//import { MenuItem } from 'primeng/api';
import { MenubarModule } from 'primeng/menubar'; // Importation correcte du module Menubar
//import { TieredMenuModule } from 'primeng/tieredmenu';
import { MegaMenuModule } from 'primeng/megamenu';
import { TieredMenu } from 'primeng/tieredmenu';
import { TieredMenuModule } from 'primeng/tieredmenu';
import { PanelMenuModule } from 'primeng/panelmenu';
import { SelectButtonModule } from 'primeng/selectbutton';
import { MenuItem } from 'primeng/api';
import { SendSmsService } from '../entities/send-sms/service/send-sms.service'; // Importer le service
import { ChartModule } from 'primeng/chart';

@Component({
  standalone: true,
  selector: 'jhi-home',
  templateUrl: './home.component.html',
  styleUrl: './home.component.scss',
  imports: [
    SharedModule,
    ChartModule,
    SelectButtonModule,
    RouterModule,
    MenubarModule,
    MegaMenuModule,
    MenuModule,
    PanelMenuModule,
    TieredMenuModule,
  ],
})
export default class HomeComponent implements OnInit, OnDestroy {
  isNavbarCollapsed = signal(true);
  account = signal<Account | null>(null);
  isRefreshed = false;
  entitiesNavbarItems: NavbarItem[] = [];
  private readonly destroy$ = new Subject<void>();
  data: any;
  totalSendMSCount: number | null = null;
  options: any;

  items1: MenuItem[] | undefined;
  items: MegaMenuItem[] = [];
  items2!: MegaMenuItem[] | undefined;

  private accountService = inject(AccountService);
  private router = inject(Router);

  stateOptions: any[] = [
    { label: '7 derniers jours', value: '1', icon: 'pi pi-calendar' },
    { label: 'Mois en cours', value: '2', icon: 'pi pi-calendar-plus' },
    { label: 'Mois précédent', value: '3', icon: 'pi pi-calendar-minus' },
    { label: 'Personnalisé', value: '4', icon: 'pi pi-sliders-h' },
  ];
  value: string = '1'; // Changed from number|string to just string
  totalSms: number | null = null;

  constructor(private sendSmsService: SendSmsService) {}

  loadSmsStats(): void {
    this.sendSmsService.getSmsStats(this.value).subscribe({
      next: data => {
        this.totalSms = data;
        console.log(data);
      },
      error: err => {
        console.error('Erreur lors de la récupération des statistiques :', err);
      },
    });
  }

  getTotalSendMSCount(): void {
    this.sendSmsService.getTotalSendMSCount().subscribe(
      count => {
        this.totalSendMSCount = count;
        console.log(`Nombre total de messages :`, count);
      },
      err => {
        console.error('Erreur lors de la récupération du nombre de messages :', err);
      },
    );
  }

  ngOnInit(): void {
    this.accountService
      .getAuthenticationState()
      .pipe(takeUntil(this.destroy$))
      .subscribe(account => {
        this.account.set(account);
        this.isRefreshed = true;
      });
  }

  login(): void {
    this.router.navigate(['/login']);
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }
}
