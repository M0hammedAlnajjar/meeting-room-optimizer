# Meeting Room Optimizer

A Spring Boot web app for staff to book meeting rooms. It recommends the smallest available room with enough seats and the right equipment, then checks the room again when the organizer confirms.

## Run locally

Install JDK 17 or 21 and Maven 3.9. From the directory containing `pom.xml`, run the following command.

```bash
mvn spring-boot:run
```

Open [localhost:8080](http://localhost:8080/). The app uses Spring Web, Spring Data JPA, Thymeleaf and an in-memory H2 database. Each restart restores the four sample rooms and clears bookings. No separate database setup is needed.

## Features

- **Rooms** lists room names, floor numbers, capacities and equipment. Add rooms or delete unused ones. Cancel a room's bookings before deleting it.
- **New booking** takes the meeting title, organizer, attendee count, date, start and end times, and optional projector and video conference requirements.
- **Room selection** checks availability, capacity and equipment. Equal-sized rooms are ordered by name. When all suitable rooms are busy, the app suggests the earliest later slot of the same duration, continuing at 08:00 the next day if needed.
- **Conflict detection** locks the selected room while checking and saving. Two bookings on the same day in the same room overlap if `newStart < existingEnd && newEnd > existingStart`. Back-to-back meetings are allowed.
- **Dashboard** shows today's schedule and each room's booked time. Utilization is `booked minutes / 600 × 100`. A 75-minute meeting uses 12.5% of the working day.
- **Bookings** lists meetings by date and time. Cancelling a booking frees its slot immediately.

Meetings must stay within 08:00–18:00 and last from 15 minutes to 4 hours. Each meeting needs at least one attendee and cannot exceed the room's capacity.

## Try the sample case

| Room | Seats | Floor | Projector | Video conference |
| --- | ---: | ---: | --- | --- |
| Alpha | 4 | 1 | No | No |
| Beta | 8 | 1 | Yes | No |
| Gamma | 12 | 2 | Yes | Yes |
| Delta | 20 | 2 | Yes | Yes |

1. On a fresh start, choose **New booking**. Enter a title and organizer, set **6 attendees**, select today's date and enter **10:00–11:00**. Check **Projector** only.
2. Choose **Find best room**. The app recommends **Beta**. Alpha is too small and Beta has the fewest unused seats among the suitable rooms.
3. Choose **Book Beta**. The dashboard now shows **10%** utilization for Beta.
4. Repeat the same request on the same date. The app recommends **Gamma**.
5. Go to **Bookings**, cancel the first meeting and repeat the search. Beta is available again.

## Tests and JSON

```bash
mvn test
```

The JUnit tests run against H2 and cover room selection, overlapping and adjacent bookings, simultaneous confirmations, working hours, duration, equipment, cancellation, utilization and alternative slots.

While the app is running, [GET /api/rooms](http://localhost:8080/api/rooms) and [GET /api/bookings](http://localhost:8080/api/bookings) return JSON.

## Screenshots

### Dashboard with example bookings

![Daily schedule with utilization for the four sample rooms](docs/screenshots/dashboard.png)

### Best-fit room for six attendees

![The booking form recommends Beta for six attendees who need a projector](docs/screenshots/recommendation.png)
