import { Component, OnInit, ViewChild, ElementRef, AfterViewInit, OnDestroy, NgZone, ChangeDetectorRef } from '@angular/core';
import { NgIf, NgForOf, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { IContact } from '../contact/contact.model';
import { Sms } from '../send-sms/send-sms.model';
import { ContactService, EntityArrayResponseType } from '../contact/service/contact.service';
import { HttpHeaders } from '@angular/common/http';
import { TOTAL_COUNT_RESPONSE_HEADER } from '../../config/pagination.constants';
import { TemplateRendererComponent } from '../template/detailMessage/template-renderer.component';
import { ScrollingModule, CdkVirtualScrollViewport } from '@angular/cdk/scrolling';
import { BehaviorSubject, Subject, Subscription, debounceTime, distinctUntilChanged, filter, fromEvent, takeUntil } from 'rxjs';
import { finalize } from 'rxjs/operators';
import { Chat } from '../chat/chat.model';
import { ChatService } from '../chat/service/chat.service';
import { forkJoin } from 'rxjs';
import { map } from 'rxjs/operators';
import { HttpResponse } from '@angular/common/http';

interface GroupedChats {
  [contactId: number]: {
    contact: IContact;
    chats: Chat[];
  };
}

@Component({
  selector: 'app-conversations',
  standalone: true,
  imports: [NgIf, NgForOf, DatePipe, FormsModule, TemplateRendererComponent, ScrollingModule],
  templateUrl: './conversations.component.html',
  styleUrl: './conversations.component.css',
})
export class ConversationsComponent implements OnInit, AfterViewInit, OnDestroy {
  @ViewChild('messagesContainer') messagesContainer!: ElementRef<HTMLElement>;
  @ViewChild('messagesViewport') messagesViewport!: CdkVirtualScrollViewport;
  @ViewChild('contactsContainer') contactsContainer!: ElementRef<HTMLElement>;

  // Chats management
  chats: Chat[] = [];
  groupedChats: GroupedChats = {};
  groupedChatsArray: Array<{ contact: IContact; chats: Chat[] }> = [];
  filteredGroupedChats: Array<{ contact: IContact; chats: Chat[] }> = [];
  totalChats = 0;
  page = 0;
  itemsPerPage = 20;
  totalPages = 0;
  totalItems = 0;
  loadingChats = false;
  searchTerm = '';
  searchSubject = new BehaviorSubject<string>('');

  // Selected contact & messages
  selectedContact?: IContact;
  selectedChat?: Chat;
  messages: Sms[] = [];
  newMessage = '';
  sending = false;

  selectedChannel?: 'WHATSAPP' | 'SMS';

  // Message pagination
  messagesPage = 0;
  messagesPerPage = 30;
  totalMessages = 0;
  noMoreMessages = false;
  loadingMessages = false;
  loadingMoreMessages = false;

  // UI controls
  showScrollButton = false;
  isScrolling = false;
  scrollTimeout: any;

  // Date grouping cache
  messageDates = new Map<number, Date>();

  // Cleanup
  private destroy$ = new Subject<void>();

  constructor(
    private chatservice: ChatService,
    private svc: ContactService,
    private zone: NgZone,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit(): void {
    this.loadChats();

    // Handle search with debounce
    this.searchSubject.pipe(debounceTime(300), distinctUntilChanged(), takeUntil(this.destroy$)).subscribe(term => {
      this.searchTerm = term;
      this.filterGroupedChats();
    });
  }

  ngAfterViewInit(): void {
    // Add window resize handler for responsive adjustments
    fromEvent(window, 'resize')
      .pipe(debounceTime(200), takeUntil(this.destroy$))
      .subscribe(() => {
        if (this.messagesViewport) {
          this.messagesViewport.checkViewportSize();
        }
      });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();

    if (this.scrollTimeout) {
      clearTimeout(this.scrollTimeout);
    }
  }

  /** Fonction pour grouper les chats par contact */
  private groupChatsByContact(chats: Chat[]): GroupedChats {
    return chats.reduce((grouped: GroupedChats, chat: Chat) => {
      const contactId = chat.contact.id;

      if (!grouped[contactId]) {
        grouped[contactId] = {
          contact: chat.contact,
          chats: [],
        };
      }

      grouped[contactId].chats.push(chat);

      return grouped;
    }, {});
  }

  selectContactChannel(contact: IContact, channel: 'WHATSAPP' | 'SMS'): void {
    this.selectedContact = contact;
    this.selectedChannel = channel;
    this.messages = [];
    this.messagesPage = 0;
    this.noMoreMessages = false;
    this.messageDates.clear();
    console.log(contact.id);
    this.chatservice.getChatsByContactIdGroupedByChannel(contact.id).subscribe(groupedChats => {
      groupedChats[channel].forEach(chat => {
        this.loadMessages(chat.chatId);
      });
    });
    // // Find the appropriate chat for this contact and channel
    // if (contact.id) {
    //   const contactChats = this.contactChatsMap.get(contact.id);
    //   if (contactChats && contactChats[channel] && contactChats[channel].length > 0) {
    //     // Take the first chat of the selected channel (you might want to implement logic to select the most recent one)
    //     this.selectedChat = contactChats[channel][0];
    //   }

    // }
  }

  /** Charger tous les chats et les grouper par contact */
  loadChats(append: boolean = false): void {
    if (!append) {
      this.page = 0;
      this.chats = [];
      this.groupedChats = {};
      this.groupedChatsArray = [];
    }

    this.loadingChats = true;

    this.chatservice.getAllChats(this.page, this.itemsPerPage).subscribe({
      next: res => {
        const totalCountHeader = res.headers.get('X-Total-Count');
        this.totalItems = totalCountHeader ? +totalCountHeader : 0;
        this.totalPages = Math.ceil(this.totalItems / this.itemsPerPage);

        const newChats = res.body ?? [];
        this.chats = append ? [...this.chats, ...newChats] : newChats;

        // Grouper les chats par contact
        this.groupedChats = this.groupChatsByContact(this.chats);
        this.groupedChatsArray = Object.values(this.groupedChats);

        // Trier par dernière mise à jour (optionnel)
        this.groupedChatsArray.forEach(group => {
          group.chats.sort((a, b) => new Date(b.lastUpdated).getTime() - new Date(a.lastUpdated).getTime());
        });

        // Trier les groupes par le chat le plus récent de chaque contact
        this.groupedChatsArray.sort((a, b) => {
          const lastChatA = a.chats[0]?.lastUpdated || '';
          const lastChatB = b.chats[0]?.lastUpdated || '';
          return new Date(lastChatB).getTime() - new Date(lastChatA).getTime();
        });

        this.totalChats = this.totalItems;
        this.filterGroupedChats();

        console.log('Chats groupés par contact :', this.groupedChatsArray);
      },
      error: err => {
        this.loadingChats = false;
        console.error('Erreur lors du chargement des chats :', err);
      },
      complete: () => {
        this.loadingChats = false;
      },
    });
  }

  /** Recherche dans les chats groupés */
  searchChats(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.searchSubject.next(input.value);
  }

  /** Filtrer les chats groupés par nom, prénom et téléphone */
  private filterGroupedChats(): void {
    if (!this.searchTerm) {
      this.filteredGroupedChats = this.groupedChatsArray;
    } else {
      const term = this.searchTerm.toLowerCase();

      this.filteredGroupedChats = this.groupedChatsArray.filter(group => {
        const contact = group.contact;

        // Recherche dans le nom du contact
        const nom = (contact.connom || '').toLowerCase();
        const nomMatches = nom.includes(term);

        // Recherche dans le prénom du contact (ajustez le nom de la propriété selon votre modèle)
        const prenom = (contact.conprenom || '').toLowerCase(); // Remplacez 'conprenom' par le nom réel de votre propriété
        const prenomMatches = prenom.includes(term);

        // Recherche dans le nom complet (nom + prénom)
        const nomComplet = `${nom} ${prenom}`.trim();
        const nomCompletMatches = nomComplet.includes(term);

        // Recherche dans le téléphone du contact
        let phoneStr = '';
        if (typeof contact.contelephone === 'string') {
          phoneStr = contact.contelephone;
        } else if (contact.contelephone && typeof contact.contelephone === 'object') {
          phoneStr = contact.contelephone.e164Number || contact.contelephone.nationalNumber || '';
        }
        const phoneMatches = phoneStr.toLowerCase().includes(term);

        // Recherche dans les numéros de téléphone formatés (sans espaces, tirets)
        const cleanPhone = phoneStr.replace(/[\s\-\(\)\.]/g, '');
        const cleanPhoneMatches = cleanPhone.includes(term.replace(/[\s\-\(\)\.]/g, ''));

        // Recherche dans les channels des chats
        const channelMatches = group.chats.some(chat => chat.channel?.toLowerCase().includes(term));

        return nomMatches || prenomMatches || nomCompletMatches || phoneMatches || cleanPhoneMatches || channelMatches;
      });
    }
  }

  /** Pagination pour les chats */
  onChatsScrollIndexChange(index: number): void {
    if (index > this.groupedChatsArray.length - 3 && !this.loadingChats && this.page + 1 < this.totalPages) {
      this.page++;
      this.loadChats(true);
    }
  }

  /** Sélectionner un contact */
  selectContact(contact: IContact): void {
    this.selectedContact = contact;
    this.selectedChat = undefined;
    this.messages = [];
    this.messagesPage = 0;
    this.noMoreMessages = false;
    this.messageDates.clear();
  }

  /** Sélectionner un chat spécifique */
  selectChat(chat: Chat): void {
    this.selectedChat = chat;
    this.selectedContact = chat.contact;
    this.messages = [];
    this.messagesPage = 0;
    this.noMoreMessages = false;
    this.messageDates.clear();
    this.loadMessages(chat.id);
  }

  /** Obtenir les chats d'un contact */
  getChatsForContact(contactId: number): Chat[] {
    return this.groupedChats[contactId]?.chats || [];
  }

  /** Vérifier si un contact a des chats WhatsApp */
  hasWhatsAppChat(contact: IContact): boolean {
    if (!contact.id) return false;
    const chats = this.getChatsForContact(contact.id);
    return chats.some(chat => chat.channel === 'WHATSAPP');
  }

  /** Vérifier si un contact a des chats SMS */
  hasSMSChat(contact: IContact): boolean {
    if (!contact.id) return false;
    const chats = this.getChatsForContact(contact.id);
    return chats.some(chat => chat.channel === 'SMS');
  }

  /** Obtenir le dernier chat d'un contact */
  getLastChatForContact(contact: IContact): Chat | undefined {
    if (!contact.id) return undefined;
    const chats = this.getChatsForContact(contact.id);
    return chats.length > 0 ? chats[0] : undefined;
  }

  /** Charger les messages d'un chat */
  loadMessages(chatId: number, page = 0, size = 20): void {
    this.messages = [];
    this.loadingMessages = true;

    this.chatservice.getMessagesByChatId(chatId).subscribe({
      next: (res: HttpResponse<Sms[]>) => {
        this.messages = res.body ?? [];
        this.totalMessages = Number(res.headers.get('X-Total-Count'));
        console.log('Messages reçus :', this.messages);

        setTimeout(() => this.scrollToBottom(), 100);
        console.log('messages ', this.messages);
      },

      error: err => {
        console.error('Erreur lors du chargement des messages :', err);
      },
      complete: () => {
        this.loadingMessages = false;
      },
    });
  }

  /** Track function for ngFor optimization */
  trackByContactId(index: number, group: { contact: IContact; chats: Chat[] }): number {
    return group.contact.id || index;
  }

  trackByChatId(index: number, chat: Chat): number {
    return chat.id || index;
  }

  trackByMessageId(index: number, message: Sms): number {
    return message.id || index;
  }

  /** Check if we should show date separator */
  showDateSeparator(message: Sms, index: number): boolean {
    if (!message.sendDate) return false;
    if (index === 0) return true;

    const currentDate = new Date(message.sendDate);
    const previousMessage = this.messages[index - 1];

    if (!previousMessage?.sendDate) return true;

    const previousDate = new Date(previousMessage.sendDate);

    return currentDate.toDateString() !== previousDate.toDateString();
  }

  /** Get message date as Date object */
  getMessageDate(message: Sms): Date {
    if (message.id && this.messageDates.has(message.id)) {
      return this.messageDates.get(message.id)!;
    }
    return new Date(message.sendDate || Date.now());
  }

  /** Handle scroll events in messages container */
  onMessageScroll(): void {
    if (!this.messagesViewport) return;

    const scrollOffset = this.messagesViewport.measureScrollOffset('top');
    const maxScroll = this.messagesViewport.measureScrollOffset('bottom');
    this.showScrollButton = maxScroll > 20;

    this.isScrolling = true;
    if (this.scrollTimeout) {
      clearTimeout(this.scrollTimeout);
    }

    this.scrollTimeout = setTimeout(() => {
      this.isScrolling = false;
      this.cdr.detectChanges();
    }, 200);
  }

  /** Scroll to bottom of messages */
  scrollToBottom(): void {
    if (this.messagesViewport) {
      this.zone.runOutsideAngular(() => {
        setTimeout(() => {
          this.messagesViewport.scrollTo({ bottom: 0, behavior: 'smooth' });
          this.showScrollButton = false;
        }, 0);
      });
    }
  }

  /** Send a new message */
  send(): void {
    //   if (!this.selectedChat || !this.newMessage.trim()) return;
    //   this.sending = true;
    //   // Create temporary message to show immediately
    //   const tempMessage: Sms = {
    //     id: Date.now(),
    //     msgdata: this.newMessage,
    //     receiver: this.selectedContact?.contelephone || '',
    //     sendDate: new Date().toISOString(),
    //     status: 'SENT',
    //     template_id: null,
    //     vars: ''
    //   };
    //   // Add to list immediately for better UX
    //   this.messages = [...this.messages, tempMessage];
    //   this.newMessage = '';
    //   // Scroll to bottom
    //   setTimeout(() => this.scrollToBottom(), 0);
    //   // TODO: Implement actual message sending
    //   this.sending = false;
  }
}
