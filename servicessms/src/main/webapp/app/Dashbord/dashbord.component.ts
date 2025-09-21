import { Component, inject, OnInit } from '@angular/core';
import { DashboardService } from './service/dashboard.service';
import { StatsResponseDTO } from './dashboard.model';

import {
  ApexAxisChartSeries,
  ApexChart,
  ApexXAxis,
  ChartType,
  ApexResponsive,
  ApexDataLabels,
  ApexStroke,
  ApexPlotOptions,
  ApexTitleSubtitle,
  ApexLegend,
  ApexNonAxisChartSeries,
} from 'ng-apexcharts';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatInputModule } from '@angular/material/input';
import { MatNativeDateModule } from '@angular/material/core';
import { FormsModule } from '@angular/forms';
import { NgClass, NgForOf, NgIf, DecimalPipe, DatePipe } from '@angular/common';
import { NgApexchartsModule } from 'ng-apexcharts';
import { AccountService } from '../core/auth/account.service';
export type ChartOptions = {
  series: ApexNonAxisChartSeries;
  chart: ApexChart;
  labels: string[];
  colors: string[];
  legend: ApexLegend;
  responsive: ApexResponsive[];
};

export type BarChartOptions = {
  series: ApexAxisChartSeries;
  chart: ApexChart;
  colors: string[];
  xaxis: ApexXAxis;
  plotOptions: ApexPlotOptions;
  title: ApexTitleSubtitle;
  dataLabels: ApexDataLabels;
  stroke: ApexStroke;
  legend: ApexLegend;
};

@Component({
  selector: 'jhi-dashbord',
  templateUrl: './dashbord.component.html',
  standalone: true,
  imports: [
    MatFormFieldModule,
    MatInputModule,
    MatDatepickerModule,
    MatNativeDateModule,
    FormsModule,
    NgForOf,
    NgClass,
    NgIf,
    DecimalPipe,
    NgApexchartsModule,
    DatePipe,
  ],
})
export default class DashbordComponent implements OnInit {
  stats: StatsResponseDTO | null = null;
  loading = false;
  errorMessage = '';
  pieChartData: any = {};
  barChartData: any = {};
  auth_account = inject(AccountService).trackCurrentAccount();
  now: Date = new Date();
  stateOptions = [
    { label: 'Total', value: '1', icon: 'pi pi-calendar' },
    { label: '7 derniers jours', value: '2', icon: 'pi pi-calendar' },
    { label: 'Mois en cours', value: '3', icon: 'pi pi-calendar-plus' },
    { label: 'Mois précédent', value: '4', icon: 'pi pi-calendar-minus' },
    { label: 'Personnalisé', value: '5', icon: 'pi pi-sliders-h' },
  ];
  value: string = '1';
  customStartDate: Date | null = null;
  customEndDate: Date | null = null;

  constructor(private dashboardService: DashboardService) {}

  ngOnInit(): void {
    this.getStatsByDateRange();
  }

  onCustomDateChange(): void {
    this.loading = true;
    this.errorMessage = '';
    this.getStatsByDateRange();
  }

  getStatsByDateRange(): void {
    this.loading = true;
    this.errorMessage = '';
    const range = this.getDateRange();
    const start = range?.start;
    const end = range?.end;

    this.dashboardService.getStatsByDateRange(start, end).subscribe({
      next: (data: StatsResponseDTO) => {
        console.log('stats', data);
        this.loading = false;
        this.stats = data;
        this.updateChartData();
        this.errorMessage = '';
      },
      error: err => {
        this.loading = false;
        this.stats = null;
        this.errorMessage = 'Erreur lors du chargement des statistiques.';
        console.error('Erreur stats :', err);
      },
    });
  }
  updateChartData(): void {
    // Données pour le graphique en secteurs
    const series = this.stats?.typeStats?.map(t => t.total) || [0, 0];
    const labels = this.stats?.typeStats?.map(t => t.type) || ['SMS', 'WHATSAPP'];

    this.pieChartData = {
      series: series,
      chart: {
        type: 'donut',
        width: 250,
        height: 250,
      },
      labels: labels,
      colors: ['#2563eb', '#22c55e'],
      legend: {
        position: 'bottom',
      },
    };
    const categories = this.stats?.typeStats?.map(t => t.type) || ['SMS', 'WHATSAPP'];

    this.barChartData = {
      series: [
        { name: 'Succès', data: this.stats?.typeStats?.map(t => t.success) || [0, 0] },
        { name: 'Échecs', data: this.stats?.typeStats?.map(t => t.failed) || [0, 0] },
        { name: 'En attente', data: this.stats?.typeStats?.map(t => t.pending) || [0, 0] },
      ],
      chart: {
        type: 'bar',
        height: 320,
        stacked: true,
      },
      colors: ['#10b981', '#ef4444', '#f59e0b'],
      xaxis: {
        categories: categories,
      },
      plotOptions: {
        bar: {
          horizontal: false,
          borderRadius: 6,
        },
      },
      title: {
        text: 'Répartition par statut et canal',
        align: 'center',
      },
    };
  }
  getDateRange(): { start: string; end: string } | null {
    const now = new Date();
    let end = new Date(now);
    let start: Date;
    switch (this.value) {
      case '2':
        start = new Date();
        start.setDate(start.getDate() - 6);
        break;
      case '3':
        start = new Date(now.getFullYear(), now.getMonth(), 1);
        break;
      case '4':
        start = new Date(now.getFullYear(), now.getMonth() - 1, 1);
        end = new Date(now.getFullYear(), now.getMonth(), 0);
        break;
      case '5':
        if (!this.customStartDate || !this.customEndDate) return null;
        start = this.customStartDate;
        end = this.customEndDate;
        break;
      default:
        return null;
    }
    start.setHours(0, 0, 0, 0);
    end.setHours(23, 59, 59, 999);
    const format = (d: Date) => d.toISOString().slice(0, 16).replace('T', ' ');
    return { start: format(start), end: format(end) };
  }

  /** Toujours fournir SMS et WHATSAPP même si absent du backend ! */

  get volumeTotal(): number {
    return this.stats?.typeStats?.reduce((acc: number, t) => acc + (t.total ?? 0), 0) ?? 0;
  }

  protected readonly Date = Date;
}
