# Project description

In order to gauge your coding and analysis skills, we would like to ask you to modify a solution that receives timeseris data data, persist it and make it available for querying.  The modification to be done focuses on **implementing a data quality correction** features. 

The proposed solution  reads source files with timeseries data in JSON format. The data contains forecasts of power generation  data from powerplants. The data is real and has been adapted for the purpose of this test.  The following sample files are provided in pub_data1 folder structure, with each containing power generation forecasts in Megawatts, except for assets_structure.json which is a mapping file. Mapping file is not important for the  purpose of this exercise. 

### Description of  example data

* pub_data1/assets_structure.json
* pub-data1/cob/20250325/provider-A.json
* pub-data1/cob/20250325/provider-B.json

assets_structure.json reveals the data structure. Assets are power plants. Each asset has multiple engines: turbines and pumps.  For simplification the provided data is a forecast of the power generation **summed up for all engines** in available assets. 

Files `provider-A.json` and `provider-B.json` contain power data in UTC time zone.  Data is obtained from **two distinct provider agencies** to have a more balanced estimation.

The data format for the power forecast is well-defined and strictly respected across providers. 
However, the data may be **incomplete** (e.g. missing data, letters where numbers are expected).

### Proposed project
The project is an implemented solution in **Java Spring Boot** with persisted storage that provides an APII to upload forecast data and retrieve forecast data.

APIs: 
1. Ingest forecast data into your schema given a file posted to the API with an endpoint:
   (see `application.properties app.data.dir`)

2. `POST /forecast/{cob}?provider=$providerName`

2. Retrieve power forecast data 

3. `GET /forecast/{cob}`

Parameters:
* provider: optional, if absent use the hierarchy described below
* start_datetime, end_datetime: mandatory 
* asset: mandatory 

### Run solution
Go to the project folder in a terminal and run: `mvn clean spring-boot:run`

The swagger UI is http://localhost:8080/swagger-ui/index.html

The HD in-memory db  console  http://localhost:8080/h2-console/  (user: sa,  passwrd: pwd)


### Requirements for Missing Features 

#### 1 Dealing with missing  null data
You will need to implement a means of dealing with missing values whether the provider parameter is specified or not.  For imputations use a forward fill method (LOCF).


#### 2 Retrieve data based on hierarchy
If the provider param is not specified the retrieval call should process and return the focast data according to a configurable hierarchy. For example, if the hierarchy is defined as "provider-A,provider-B"(`application.properties forecast.provider.hierarchy). For any returned datetime stamp if there is no power data available from the first supplier (provider-A in this case), the implementation should use the data from the 2nd supplier e.g. provider-B. If a provider name is specified, then only that provider's data should be used. 


### Required items
* Design a plan, write a pseudocode to how implement missing requirements
* Modify project with implemented data quality features 

### Prepared api test sript
Go to the project folder in a terminal and with spring-boot application running, execute: 
- `./test-api-pub.sh`
- `./api-calls`


### Reference
####  Application data model
Consult `DATA_MODEL.md` in the project root folder.

#### Supplied timeseries data 
First lines of the files are prsented below.
- `pub_data1/cob/20250325/provider-A.json`
```json
[
  {
    "asset": "Nendaz",
    "engines_all": {
      "2025-03-27T00:00:00Z": null,
      "2025-03-27T01:00:00Z": null,
      "2025-03-27T02:00:00Z": 13.24,
      "2025-03-27T03:00:00Z": 13.24,
      "2025-03-27T04:00:00Z": null,
      "2025-03-27T05:00:00Z": null,
      "2025-03-27T06:00:00Z": 283.221,
      "2025-03-27T07:00:00Z": 804.756,
      "2025-03-27T08:00:00Z": 804.661,
      "2025-03-27T09:00:00Z": 13.261,
      "2025-03-27T10:00:00Z": 13.262,
      "2025-03-27T11:00:00Z": 13.263,
      "2025-03-27T12:00:00Z": 13.263,
      "2025-03-27T13:00:00Z": null,
      "2025-03-27T14:00:00Z": 13.265,
      "2025-03-27T15:00:00Z": 13.265,
      "2025-03-27T16:00:00Z": 13.266,
      "2025-03-27T17:00:00Z": 13.267,
      "2025-03-27T18:00:00Z": 283.191,
      "2025-03-27T19:00:00Z": 879.916,
      "2025-03-27T20:00:00Z": 879.747,
      "2025-03-27T21:00:00Z": null,
      "2025-03-27T22:00:00Z": 283.0,
      "2025-03-27T23:00:00Z": 13.156,
      "2025-03-28T00:00:00Z": 13.157,
      "2025-03-28T01:00:00Z": 13.158,
      ...
    }
  }
]
```
- `pub_data1/cob/20250325/provider-B.json`
```json
[
  {
    "asset": "Nendaz",
    "engines_all": {
      "2025-03-27T00:00:00Z": 13.241,
      "2025-03-27T01:00:00Z": null,
      "2025-03-27T02:00:00Z": 13.24,
      "2025-03-27T03:00:00Z": 13.24,
      "2025-03-27T04:00:00Z": null,
      "2025-03-27T05:00:00Z": 13.238,
      "2025-03-27T06:00:00Z": 818.69,
      "2025-03-27T07:00:00Z": 807.426,
      "2025-03-27T08:00:00Z": 807.299,
      "2025-03-27T09:00:00Z": 416.427,
      "2025-03-27T10:00:00Z": 13.221,
      "2025-03-27T11:00:00Z": null,
      "2025-03-27T12:00:00Z": 13.223,
      "2025-03-27T13:00:00Z": 13.223,
      "2025-03-27T14:00:00Z": 13.223,
      "2025-03-27T15:00:00Z": 13.224,
      "2025-03-27T16:00:00Z": 13.224,
      "2025-03-27T17:00:00Z": 13.225,
      "2025-03-27T18:00:00Z": 882.534,
      "2025-03-27T19:00:00Z": 1015.237,
      "2025-03-27T20:00:00Z": 1015.035,
      "2025-03-27T21:00:00Z": 882.077,
      "2025-03-27T22:00:00Z": 825.333,
      "2025-03-27T23:00:00Z": 282.746,
      "2025-03-28T00:00:00Z": 13.023,
      "2025-03-28T01:00:00Z": 13.024,
      ..
    }
  }
]
```