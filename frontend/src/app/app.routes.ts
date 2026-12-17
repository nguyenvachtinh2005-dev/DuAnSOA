
import { Routes } from '@angular/router';
import { AdminLayout } from './shared/components/admin-layout/admin-layout';
import { AdminDashboard } from './features/admin/dashboard/admin-dashboard';
import { StatisticsComponent } from './features/statistics/statistics';

export const routes: Routes = [
  {
    path: '',
    component: AdminLayout,
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: AdminDashboard },
      { path: 'admin/reports',
        component: StatisticsComponent },
    ],
  },
  {
    path: '**',
    redirectTo: 'dashboard',
  },
];
