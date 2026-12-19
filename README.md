# HomeKey Budget — Pixel 10 Pro XL House-Savings & Budgeting App

Native Kotlin + Jetpack Compose + Material 3 + Room SQLite budgeting & home-buying planner crafted for the **Google Pixel 10 Pro XL**.

## Highlights
- **Real Cash-to-Close House Vault**: Tracks Down Payment, Closing Costs, and Move-In / 3-Month Safety Buffer with live **HYSA APY monthly compound interest** projections, target buy-date pacing, and 5 homebuyer readiness milestones.
- **House-First Monthly Budgeting**: Locks your monthly house contribution first, computes real-time **Safe-to-Spend Remaining** (`$/day` allowance), tracks Needs / Wants / Debt category envelopes, manages recurring bills with 1-tap paid logging, and lets you sweep unspent flexible budget surplus straight into your House Fund.
- **"What-If" Cutback & Timeline Simulator**: Interactive per-category trim sliders, 1-tap savings playbooks, side-income & tax-refund/windfall boosters, dual-curve HYSA trajectory chart, and 1-tap commit to your live budget.
- **Affordability & PITI Mortgage Calculator**: Full Principal & Interest, Property Tax, Homeowners Insurance, HOA, and automatic PMI (<20% down) with 80% LTV drop-off countdown, **28/36 DTI ratio verdict**, **Recommended Max Affordable Home Price solver**, Rent vs. Mortgage delta, and **Live US 30Y/15Y Freddie Mac PMMS rate fetcher** (cached offline).
- **True Offline + Online Architecture**:
  - 100% offline-first Room SQLite vault with live `ConnectivityManager` online/offline indicator and automatic pending-sync queue.
  - Zero-setup **Pixel Google Drive Live File Sync** (Storage Access Framework persistable URI), direct **Google Drive REST API v3** sync, optional custom HTTPS endpoint sync, and 1-tap CSV/JSON export.
- **Pixel 10 Pro XL Home Screen Widget & App Shortcuts**: Live 4×2 resizable widget displaying house-fund progress, projected keys date, monthly safe-to-spend, and 1-tap `+ Expense` / `+ House $` actions.
