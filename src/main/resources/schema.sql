-- Plant 表
CREATE TABLE IF NOT EXISTS Plant (
                                     id INTEGER PRIMARY KEY AUTOINCREMENT,
                                     name TEXT NOT NULL,
                                     species TEXT,
                                     purchase_date TEXT,
                                     photo_path TEXT
);

-- Task 表
CREATE TABLE IF NOT EXISTS Task (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                                    plant_id INTEGER NOT NULL,
                                    activity TEXT NOT NULL,
                                    interval_days INTEGER NOT NULL,
                                    next_due TEXT NOT NULL,
                                    FOREIGN KEY (plant_id) REFERENCES Plant(id)
    );
