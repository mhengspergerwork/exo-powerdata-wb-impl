# Power Forecast Data Model

## Overview

The Power Forecast application manages time-series data for power generation forecasts across different assets and providers. The data model consists of two main entities that support efficient storage and retrieval of forecasting data.

## Entity Relationship Diagram

```
┌─────────────────┐         ┌──────────────────────┐
│     Asset       │ 1    N  │    ForecastData      │
├─────────────────┤◄────────┤──────────────────────┤
│ id (PK)         │         │ id (PK)              │
│ name (UNIQUE)   │         │ forecast_cob_version │
└─────────────────┘         │ provider             │
                            │ asset_id (FK)        │
                            │ forecast_ts          │
                            │ power_mw             │
                            └──────────────────────┘
```

## Database Tables

### 1. assets

**Purpose**: Master table storing unique asset identifiers for power generation facilities.

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | BIGINT | PRIMARY KEY, AUTO_INCREMENT | Unique identifier for each asset |
| `name` | VARCHAR(50) | NOT NULL, UNIQUE | Asset name/identifier (e.g., "Nendaz") |



### 2. forecast_data

**Purpose**: Time-series table storing power forecast data points for different assets, providers, and timestamps.

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | BIGINT | PRIMARY KEY, AUTO_INCREMENT | Unique identifier for each forecast record |
| `forecast_cob_version` | DATE | NOT NULL | Close of Business date (forecast version) |
| `provider` | VARCHAR(20) | NOT NULL | Data provider identifier (e.g., "provider-A") |
| `asset_id` | BIGINT | NOT NULL, FOREIGN KEY → assets(id) | Reference to the asset |
| `forecast_ts` | TIMESTAMP WITH TIME ZONE | NOT NULL | Forecast timestamp (when the forecast is for) |
| `power_mw` | DOUBLE | NULLABLE | Forecasted power generation in megawatts |

