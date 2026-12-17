#/bin/sh


# upoad
curl -s -X POST http://localhost:8080/forecast/20250325?provider=provider-A | jq

curl -s -X POST http://localhost:8080/forecast/20250325?provider=provider-B | jq


#retrieval
 # with provider specified
 url='http://localhost:8080/forecast/20250325?asset=Nendaz&start_datetime=2025-03-27T00:00:00Z&end_datetime=2025-03-27T03:00:00Z&provider=provider-A' ; curl -s -X GET $url | jq

 # with provider unspecified
 #url='http://localhost:8080/forecast/20250325?asset=Nendaz&start_datetime=2025-03-27T00:00:00Z&end_datetime=2025-04-01T00:00:00Z' ; curl -s -X GET $url  | jq
