import { Component, inject, OnInit, RendererFactory2, Renderer2, HostListener, computed } from '@angular/core';
import { RouterOutlet, Router, NavigationEnd } from '@angular/router';
import { TranslateService, LangChangeEvent } from '@ngx-translate/core';
import dayjs from 'dayjs/esm';

import { AccountService } from 'app/core/auth/account.service';
import { AppPageTitleStrategy } from 'app/app-page-title-strategy';
import FooterComponent from '../footer/footer.component';
import PageRibbonComponent from '../profiles/page-ribbon.component';
import { MegaMenuModule } from 'primeng/megamenu';
import { MegaMenuItem } from 'primeng/api';
import { ToastComponent } from '../../entities/toast/toast.component';
import { filter } from 'rxjs/operators';
import { NgClass, NgForOf, NgIf } from '@angular/common';
import { LoginService } from '../../login/login.service';
@Component({
  standalone: true,
  selector: 'jhi-main',
  templateUrl: './main.component.html',
  styleUrls: ['./main.component.scss'],
  providers: [AppPageTitleStrategy],
  imports: [RouterOutlet, FooterComponent, MegaMenuModule, PageRibbonComponent, ToastComponent, NgClass, NgIf, NgForOf],
})
export default class MainComponent implements OnInit {
  private renderer: Renderer2;
  isAccountMenuOpen = false;
  private loginService = inject(LoginService);
  items = computed((): MegaMenuItem[] => {
    const admin = this.isAdmin;
    return [
      {
        label: 'Accueil',
        icon: 'pi pi-home',
        routerLink: ['/dashbord'],
        styleClass: 'menuContclass',
      },
      {
        label: 'SMS',
        styleClass: 'menuitemclass',
        icon: 'pi pi-comments',
        routerLink: ['/send-sms'],
      },
      {
        label: 'Whatsapp',
        styleClass: 'menuitemclass',
        icon: 'pi pi-comments',

        routerLink: ['/send-whatsapp'],
      },
      {
        label: 'Conversations',
        styleClass: 'menuitemclass',
        icon: ' pi pi-comments',
        routerLink: ['/conversations'],
      },
      {
        label: 'Modèles',
        styleClass: 'menuitemclass',
        icon: 'pi pi-file',
        routerLink: ['/template'],
      },

      {
        label: 'Destinataires',
        icon: '',
        items: [
          [
            {
              items: [
                { label: 'Destinataire', routerLink: ['/contact'] },
                { label: ' groupe contact', routerLink: ['/groupe'] },
              ],
            },
          ],
        ],
      },

      {
        label: 'Services',
        // L'item Services n'est affiché que si l'utilisateur est admin.
        visible: admin,
        icon: '',
        items: [
          [
            {
              items: [
                { label: 'Sending Sms', styleClass: 'menuitemclass', routerLink: ['/send-sms'] },
                { label: 'Nettoyage', styleClass: 'menuitemclass', routerLink: ['/contact'] },
                { label: 'OTP', routerLink: ['/otp-storage'] },
              ],
            },
          ],
        ],
      },
      {
        label: 'Configuration',
        styleClass: 'menuitemclass',
        icon: ' pi pi-key',
        routerLink: ['/config'],
      },

      {
        label: 'Autres',
        visible: admin,
        items: [
          [
            {
              items: [
                { label: 'Company', routerLink: ['/company'] },
                { label: 'Abonnement', styleClass: 'menuitemclass', routerLink: ['/abonnement'] },
                { label: 'Plan abonnement', routerLink: ['/planabonnement'] },
                { label: 'TokensApp', routerLink: ['/tokens-app'] },
                { label: 'Application', routerLink: ['/application'] },
                { label: 'Utilisateurs', routerLink: ['/extended-user'] },
                { label: 'Service', routerLink: ['/service'] },
                { label: 'Api', routerLink: ['/sapi'] },
                { label: 'User Service', routerLink: ['/user-service'] },
                { label: 'User token api', routerLink: ['/user-token-api'] },
                { label: 'participant', routerLink: ['/participant'] },
                { label: 'choix', routerLink: ['/choix'] },
                { label: 'question', routerLink: ['/question'] },
                { label: 'reponse', routerLink: ['/reponse'] },
                { label: 'conversation', routerLink: ['/conversation'] },
              ],
            },
          ],
        ],
      },
      {
        label: 'Administration',
        visible: admin,
        icon: '',
        items: [
          [
            {
              items: [
                {
                  label: 'authority',
                  routerLink: ['/authority'],
                  icon: 'pi pi-key',
                  styleClass: 'menuitemclass',
                },
                {
                  label: 'Gestion des utilisateurs',
                  icon: 'pi pi-users',
                  routerLink: ['/admin/user-management'],
                },
                { label: 'Métriques', routerLink: ['/admin/metrics'] },
                { label: 'Diagnostics', routerLink: ['/admin/health'] },
                { label: 'Configuration', routerLink: ['/admin/configuration'] },
                { label: 'Logs', routerLink: ['/admin/logs'] },
                { label: 'API', routerLink: ['/admin/docs'] },
              ],
            },
          ],
        ],
      },
    ];
  });
  private router = inject(Router);
  private appPageTitleStrategy = inject(AppPageTitleStrategy);
  private accountService = inject(AccountService);
  private translateService = inject(TranslateService);
  private rootRenderer = inject(RendererFactory2);
  account = inject(AccountService).trackCurrentAccount();

  constructor() {
    this.renderer = this.rootRenderer.createRenderer(document.querySelector('html'), null);
    console.log('account', this.account);
  }

  ngOnInit(): void {
    // Ajoutez ce code pour réinitialiser le défilement après chaque navigation
    this.router.events.pipe(filter(event => event instanceof NavigationEnd)).subscribe(() => {
      window.scrollTo(0, 0);
    });
    this.checkScreenSize();
  }
  sidebarOpen = true;
  submenuOpenIndex: number | null = null;
  hoverItemIndex: number | null = null;
  get hideSideBar(): boolean {
    return !this.isAdminOrPartner;
  }
  toggleAccountMenu() {
    this.isAccountMenuOpen = !this.isAccountMenuOpen;
  }
  get isHomePage(): boolean {
    return this.router.url === '/' || this.router.url === '';
  }

  goToRoute(route: string) {
    this.toggleAccountMenu();
    this.router.navigate(['/' + route]);
  }
  // Responsiveness handling
  @HostListener('window:resize')
  onResize() {
    this.checkScreenSize();
  }

  checkScreenSize() {
    // Close sidebar on mobile by default
    if (window.innerWidth < 768) {
      this.sidebarOpen = false;
    } else {
      this.sidebarOpen = true;
    }
  }

  toggleSidebar() {
    this.sidebarOpen = !this.sidebarOpen;
    // Close any open submenu when toggling sidebar
    this.submenuOpenIndex = null;
  }

  toggleSubmenu(index: number) {
    if (this.submenuOpenIndex === index) {
      this.submenuOpenIndex = null;
    } else {
      this.submenuOpenIndex = index;
    }
  }

  // Hover effects for collapsed sidebar
  setHoverItem(index: number) {
    if (!this.sidebarOpen) {
      this.hoverItemIndex = index;
    }
  }

  clearHoverItem() {
    this.hoverItemIndex = null;
  }

  // Get menu items from your service/component

  login(): void {
    this.router.navigate(['/login']);
  }
  // Just a placeholder - replace with your actual logic
  get isAdmin(): boolean {
    const account = this.accountService.trackCurrentAccount()();
    return account ? account.authorities.includes('ROLE_ADMIN') : false;
  }
  get isAdminOrPartner(): boolean {
    const account = this.accountService.trackCurrentAccount()();
    return account ? account.authorities.includes('ROLE_ADMIN') || account.authorities.includes('ROLE_PARTNER') : false;
  }
  logout(): void {
    this.loginService.logout();
    this.isAccountMenuOpen = false;
    this.isAccountMenuOpen = true;
    this.router.navigate(['']);
  }
}
