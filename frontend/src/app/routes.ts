import { Routes } from "@angular/router";
import { signedIn, administrator } from "./core/api";
import { Login } from "./features/auth/login";
import { Shell } from "./layout/shell";
import { Dashboard } from "./features/dashboard/dashboard";
import { Records } from "./features/records/records";
import { Sales } from "./features/sales/sales";
import { Lumus } from "./features/lumus/lumus";
import { Targets } from "./features/targets/targets";
export const routes: Routes = [
  { path: "login", component: Login },
  {
    path: "",
    component: Shell,
    canActivate: [signedIn],
    children: [
      { path: "", pathMatch: "full", redirectTo: "dashboard" },
      { path: "dashboard", component: Dashboard },
      { path: "lumus", component: Lumus },
      { path: "reports", component: Dashboard, data: { report: true } },
      { path: "sales", component: Sales },
      { path: "targets", component: Targets },
      {
        path: "inventory",
        component: Records,
        data: { resource: "inventory" },
      },
      { path: "movements", component: Records, data: { resource: "inventory/movements" } },
      { path: "products", component: Records, data: { resource: "products" } },
      { path: "stores", component: Records, data: { resource: "stores" } },
      {
        path: "suppliers",
        component: Records,
        data: { resource: "suppliers" },
      },
      {
        path: "companies",
        component: Records,
        data: { resource: "companies" },
      },
      {
        path: "departments",
        component: Records,
        data: { resource: "departments" },
      },
      { path: "roles", component: Records, data: { resource: "roles" } },
      {
        path: "users",
        component: Records,
        canActivate: [administrator],
        data: { resource: "users" },
      },
    ],
  },
  { path: "**", redirectTo: "dashboard" },
];
