
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

enum ReservationStatus {
    CONFIRMED,
    CANCELLED
}

class Table {
    private final int tableId;
    private final int capacity;

    public Table(int tableId, int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.tableId = tableId;
        this.capacity = capacity;
    }

    public int getTableId() {
        return tableId;
    }

    public int getCapacity() {
        return capacity;
    }
}

class Restaurant {
    private final String name;
    private final List<Table> tables;

    public Restaurant(String name) {
        this.name = name;
        this.tables = new ArrayList<>();
    }

    public void addTable(Table table) {
        tables.add(table);
    }

    public List<Table> getTables() {
        return Collections.unmodifiableList(tables);
    }

    public String getName() {
        return name;
    }
}

interface Reservable {
    void cancel();
}

class Reservation implements Reservable {
    private final String reservationId;
    private final String customerName;
    private final Table table;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private ReservationStatus status;

    public Reservation(
            String reservationId,
            String customerName,
            Table table,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        this.reservationId = reservationId;
        this.customerName = customerName;
        this.table = table;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = ReservationStatus.CONFIRMED;
    }

    public String getReservationId() {
        return reservationId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public Table getTable() {
        return table;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    @Override
    public void cancel() {
        if (status == ReservationStatus.CANCELLED) {
            throw new IllegalStateException("Reservation already cancelled");
        }
        status = ReservationStatus.CANCELLED;
    }
}

class ReservationService {

    private final Restaurant restaurant;

    private final Map<String, Reservation> reservations;

    private final AtomicLong reservationCounter;

    public ReservationService(Restaurant restaurant) {
        this.restaurant = restaurant;
        this.reservations = new HashMap<>();
        this.reservationCounter = new AtomicLong(1);
    }

    public synchronized Reservation createReservation(
            String customerName,
            int numberOfGuests,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        validateInput(customerName, numberOfGuests, startTime, endTime);

        Table availableTable = findAvailableTable(
                numberOfGuests,
                startTime,
                endTime
        );

        if (availableTable == null) {
            throw new IllegalStateException(
                    "No table available for the requested time slot"
            );
        }

        String reservationId = "RES-" + reservationCounter.getAndIncrement();

        Reservation reservation = new Reservation(
                reservationId,
                customerName,
                availableTable,
                startTime,
                endTime
        );

        reservations.put(reservationId, reservation);

        return reservation;
    }

    private void validateInput(
            String customerName,
            int numberOfGuests,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        if (customerName == null || customerName.trim().isEmpty()) {
            throw new IllegalArgumentException("Customer name is required");
        }

        if (numberOfGuests <= 0) {
            throw new IllegalArgumentException("Invalid guest count");
        }

        if (startTime == null || endTime == null ||
                !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("Invalid reservation time");
        }
    }

    private Table findAvailableTable(
            int numberOfGuests,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        for (Table table : restaurant.getTables()) {

            if (table.getCapacity() < numberOfGuests) {
                continue;
            }

            boolean isAvailable = true;

            for (Reservation reservation : reservations.values()) {

                if (reservation.getStatus() == ReservationStatus.CANCELLED) {
                    continue;
                }

                if (reservation.getTable().getTableId() == table.getTableId()) {

                    boolean overlaps =
                            startTime.isBefore(reservation.getEndTime()) &&
                                    endTime.isAfter(reservation.getStartTime());

                    if (overlaps) {
                        isAvailable = false;
                        break;
                    }
                }
            }

            if (isAvailable) {
                return table;
            }
        }

        return null;
    }

    public synchronized void cancelReservation(String reservationId) {

        Reservation reservation = reservations.get(reservationId);

        if (reservation == null) {
            throw new IllegalArgumentException("Reservation not found");
        }

        reservation.cancel();
    }

    public synchronized Reservation getReservation(String reservationId) {

        Reservation reservation = reservations.get(reservationId);

        if (reservation == null) {
            throw new IllegalArgumentException("Reservation not found");
        }

        return reservation;
    }

    public synchronized List<Reservation> getAllReservations() {
        return new ArrayList<>(reservations.values());
    }
}

public class RestaurantReservationApp {

    public static void main(String[] args) {

        Restaurant restaurant = new Restaurant("ABC Restaurant");

        restaurant.addTable(new Table(1, 2));
        restaurant.addTable(new Table(2, 4));
        restaurant.addTable(new Table(3, 4));
        restaurant.addTable(new Table(4, 6));

        ReservationService reservationService =
                new ReservationService(restaurant);

        LocalDateTime startTime =
                LocalDateTime.of(2026, 12, 10, 19, 0);

        LocalDateTime endTime =
                LocalDateTime.of(2026, 12, 10, 21, 0);

        try {

            Reservation reservation1 =
                    reservationService.createReservation(
                            "John",
                            3,
                            startTime,
                            endTime
                    );

            System.out.println("Reservation created successfully");
            System.out.println("Reservation ID: " +
                    reservation1.getReservationId());
            System.out.println("Customer: " +
                    reservation1.getCustomerName());
            System.out.println("Table ID: " +
                    reservation1.getTable().getTableId());

            Reservation reservation2 =
                    reservationService.createReservation(
                            "David",
                            2,
                            startTime,
                            endTime
                    );

            System.out.println("\nSecond reservation created");
            System.out.println("Reservation ID: " +
                    reservation2.getReservationId());
            System.out.println("Table ID: " +
                    reservation2.getTable().getTableId());

            reservationService.cancelReservation(
                    reservation1.getReservationId()
            );

            System.out.println("\nReservation cancelled successfully");

            System.out.println("\nAll Reservations:");

            for (Reservation reservation :
                    reservationService.getAllReservations()) {

                System.out.println(
                        reservation.getReservationId() +
                                " | Customer: " + reservation.getCustomerName() +
                                " | Table: " + reservation.getTable().getTableId() +
                                " | Status: " + reservation.getStatus()
                );
            }

        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}