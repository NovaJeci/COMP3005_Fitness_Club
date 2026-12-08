package app;

import models.*;
import util.Tx;

public class AdminDataSeeder {

    public static void seedFacilities() {

        Tx.run(session -> {

            Admin admin = session.createQuery(
                            "from Admin a where a.email = :email",
                            Admin.class)
                    .setParameter("email", "admin@fitnessclub.example")
                    .uniqueResult();

            if (admin == null) {
                admin = new Admin(
                        "Alex", "Morgan",
                        "admin@fitnessclub.example");

                session.persist(admin);
            }

            Room room = session.createQuery(
                            "from Room r where r.name = :name",
                            Room.class)
                    .setParameter("name", "Main Gym")
                    .uniqueResult();

            if (room == null) {
                room = new Room("Main Gym", 30, "GYM");
                session.persist(room);
            }

            for (String name : new String[]{
                    "Treadmill", "Exercise Bike", "Rowing Machine"}) {

                Long count = session.createQuery(
                                "select count(e) from Equipment e "
                                        + "where e.name = :name "
                                        + "and e.room.id = :roomId",
                                Long.class)
                        .setParameter("name", name)
                        .setParameter("roomId", room.getId())
                        .getSingleResult();

                if (count == 0) {
                    session.persist(new Equipment(room, name));
                }
            }
        });
    }
}

