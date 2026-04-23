# Smart Campus API - 5COSC022W Coursework

This is my JAX-RS REST API for the Smart Campus coursework. The API manages rooms and sensors on a university campus. I used Jersey with an embedded Grizzly server and all data is stored in memory using HashMaps (no database).

## How to run

You need JDK 17 and NetBeans (or Maven installed separately).

1. Open NetBeans and go to File > Open Project, then select the smartcampus folder
2. Right click the project and click Clean and Build, wait for it to finish downloading dependencies
3. Right click again and click Run
4. You should see "Smart Campus API started at: http://localhost:8080/api/v1/" in the output
5. The server is now running, open Postman to test it

To stop the server press ENTER in the NetBeans output panel.

You can also run it from command line after building:
java -jar target/smartcampus-1.0-SNAPSHOT.jar

## What the API does

The API has three main resources - Rooms, Sensors and SensorReadings. Rooms contain sensors and sensors have a history of readings. The base URL is http://localhost:8080/api/v1/

Endpoints available:
- GET /rooms - get all rooms
- POST /rooms - create a room
- GET /rooms/{roomId} - get one room
- DELETE /rooms/{roomId} - delete a room (will fail with 409 if the room has sensors)
- GET /sensors - get all sensors, can filter with ?type=CO2 for example
- POST /sensors - register a sensor (roomId must exist or you get 422)
- GET /sensors/{sensorId} - get one sensor
- GET /sensors/{sensorId}/readings - get reading history for a sensor
- POST /sensors/{sensorId}/readings - add a new reading (fails with 403 if sensor is in MAINTENANCE)

## Sample curl commands

Get all rooms:
curl -X GET http://localhost:8080/api/v1/rooms

Create a room:
curl -X POST http://localhost:8080/api/v1/rooms -H "Content-Type: application/json" -d '{"id":"ENG-205","name":"Engineering Workshop","capacity":40}'

Try to delete a room that has sensors (will get 409):
curl -X DELETE http://localhost:8080/api/v1/rooms/LIB-301

Create a sensor with a fake roomId (will get 422):
curl -X POST http://localhost:8080/api/v1/sensors -H "Content-Type: application/json" -d '{"id":"TEMP-999","type":"Temperature","status":"ACTIVE","currentValue":0.0,"roomId":"FAKE-999"}'

Filter sensors by type:
curl -X GET "http://localhost:8080/api/v1/sensors?type=CO2"

Add a reading to a sensor:
curl -X POST http://localhost:8080/api/v1/sensors/TEMP-001/readings -H "Content-Type: application/json" -d '{"value":24.7}'

Try to add reading to a MAINTENANCE sensor (will get 403):
curl -X POST http://localhost:8080/api/v1/sensors/OCC-001/readings -H "Content-Type: application/json" -d '{"value":5.0}'

## Report - Answers to questions

Part 1.1 - JAX-RS lifecycle and data management

By default JAX-RS creates a new instance of each resource class for every single request that comes in, so its request-scoped. This means you cant store data as instance variables inside resource classes because they get thrown away after each request. To get around this i used a singleton DataStore class which stays alive for the whole time the server is running. All resource classes call DataStore.getInstance() to access the same shared data. Since multiple requests can hit the server at the same time i used ConcurrentHashMap instead of a regular HashMap so that reads and writes dont clash with each other and cause data corruption.

Part 1.2 - HATEOAS

HATEOAS means that when you call an API endpoint the response includes links to other related endpoints, rather than the client having to figure out URLs from documentation. So for example the discovery endpoint returns links to /api/v1/rooms and /api/v1/sensors directly in the JSON. This is useful for client developers because they dont need to read separate static docs to know what URLs exist, they can just follow the links in the response. It also means if the server changes a URL the client doesnt break as long as it follows the links.

Part 2.1 - Returning IDs vs full objects

If you return only IDs in a list response then the response is very small which is good for bandwidth, but the client then has to make a separate GET request for each ID to get the actual data which creates a lot of extra requests. Returning full objects means the client gets everything in one go which is more convenient but the response can get quite large if there are thousands of rooms. For this project i returned full objects since the dataset is small, but in a real system with lots of rooms you would want pagination.

Part 2.2 - Is DELETE idempotent

Yes DELETE is idempotent in my implementation. Idempotent means calling it multiple times has the same effect as calling it once. If you DELETE a room that exists and has no sensors it returns 204 and removes the room. If you call DELETE again on that same room it no longer exists so it just returns 204 again without doing anything. The end result is the same both times - the room doesnt exist. If the room has sensors then every DELETE call returns 409 consistently which is also idempotent.

Part 3.1 - @Consumes and content type mismatches

The @Consumes(MediaType.APPLICATION_JSON) annotation tells JAX-RS that this endpoint only accepts requests with Content-Type: application/json. If a client sends the request with Content-Type: text/plain or application/xml then JAX-RS will reject the request automatically before it even reaches my code and return a 415 Unsupported Media Type error. I dont need to write any code to handle this, JAX-RS does it for me.

Part 3.2 - Query params vs path params for filtering

Using a query parameter like GET /sensors?type=CO2 is better than putting the filter in the path like GET /sensors/type/CO2 for a few reasons. Query params are optional by nature so GET /sensors still works without any filter, whereas path params would need a completely separate route. Also if you want to filter by multiple things like type and status at the same time, query params handle this naturally with ?type=CO2&status=ACTIVE but doing this with path segments gets messy. Path segments should identify a specific resource not filter a collection.

Part 4.1 - Sub-resource locator pattern

Instead of putting all the endpoint logic in one giant class, the sub-resource locator pattern lets you delegate part of the URL to a separate class. In my code SensorResource handles /sensors/{sensorId} and then returns a new SensorReadingResource object to handle /sensors/{sensorId}/readings. This keeps the code organised because sensor logic and reading logic are in separate files. If the API grows bigger this becomes really important because one massive class with every endpoint in it would be very hard to maintain and debug. Each class has one job which makes it easier to test too.

Part 5.2 - 422 vs 404 for missing references

When a client posts a sensor with a roomId that doesnt exist, returning 404 would be confusing because 404 means the URL you requested was not found but the URL /api/v1/sensors is perfectly valid. The problem isnt the URL, its the data inside the request body. 422 Unprocessable Entity is more accurate because it means i understood your request and the JSON is valid but the data inside doesnt make sense, which is exactly whats happening - the roomId references something that doesnt exist.

Part 5.4 - Security risks of exposing stack traces

If a Java stack trace gets returned to an API consumer it can reveal a lot of information that helps attackers. It shows the full file paths on the server which reveals the directory structure. It shows which libraries are being used and their exact version numbers so attackers can look up known vulnerabilities for those versions. It also shows class names and method names and line numbers which gives attackers a partial map of how the code works. My global exception mapper catches all unexpected errors and returns a generic 500 message to the client while logging the full trace on the server side only.

Part 5.5 - Why filters are better than manual logging

If i put Logger.info() calls inside every single resource method i would need to add it to every new endpoint i create and if i want to change the format i have to go through every method to update it. Using a JAX-RS filter means the logging happens automatically for every request and response without touching the resource methods at all. Its also more consistent because i cant accidentally forget to add logging to a new endpoint. The resource methods stay focused on the actual business logic and the filter handles the logging separately.
