import { Routes } from '@angular/router';

import { Home } from './pages/home/home';
import { Dashboard } from './pages/dashboard/dashboard';
import { Customers } from './pages/customers/customers';
import { Accounts } from './pages/accounts/accounts';
import { Transactions } from './pages/transactions/transactions';
import { Interest } from './pages/interest/interest';
import { Reports } from './pages/reports/reports';

export const routes: Routes = [

  { path: '', component: Home, pathMatch: 'full' },

  { path: 'home', redirectTo: '', pathMatch: 'full' },

  { path: 'dashboard', component: Dashboard },

  { path: 'customers', component: Customers },

  { path: 'accounts', component: Accounts },

  { path: 'transactions', component: Transactions },

  { path: 'interest', component: Interest },

  { path: 'reports', component: Reports },

  { path: '**', redirectTo: '' }

];