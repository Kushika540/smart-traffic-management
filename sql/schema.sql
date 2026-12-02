-- =====================================================================
-- AI-Powered Smart Traffic Management System using Edge Computing
-- MySQL schema: 19 normalized tables + demo data
-- Run:  mysql -u root -p < sql/schema.sql
-- WARNING: drops and recreates the smart_traffic database.
-- =====================================================================
DROP DATABASE IF EXISTS smart_traffic;
CREATE DATABASE smart_traffic CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE smart_traffic;

-- 1. Users ------------------------------------------------------------
CREATE TABLE users (
  user_id       INT AUTO_INCREMENT PRIMARY KEY,
  username      VARCHAR(50)  NOT NULL UNIQUE,
  password_hash CHAR(64)     NOT NULL,              -- SHA-256 hex
  full_name     VARCHAR(100) NOT NULL,
  role          ENUM('ADMIN','POLICE','OPERATOR','EMERGENCY','MAINTENANCE','AI_ENGINEER') NOT NULL,
  active        BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. AI_Models --------------------------------------------------------
CREATE TABLE ai_models (
  model_id    INT AUTO_INCREMENT PRIMARY KEY,
  model_name  VARCHAR(80)  NOT NULL,
  version     VARCHAR(20)  NOT NULL,
  task        VARCHAR(80)  NOT NULL,
  accuracy    DECIMAL(5,2) NOT NULL,
  deployed_on DATE         NOT NULL,
  UNIQUE (model_name, version)
);

-- 3. Edge_Nodes -------------------------------------------------------
CREATE TABLE edge_nodes (
  node_id        VARCHAR(10) PRIMARY KEY,
  device_type    VARCHAR(40) NOT NULL,
  ip_address     VARCHAR(40) NOT NULL,
  model_id       INT,
  status         ENUM('ONLINE','OFFLINE','DEGRADED') NOT NULL DEFAULT 'OFFLINE',
  last_heartbeat TIMESTAMP NULL,
  cpu_usage      DECIMAL(5,2) DEFAULT 0,
  memory_usage   DECIMAL(5,2) DEFAULT 0,
  latency_ms     INT DEFAULT 0,
  fps            DECIMAL(5,2) DEFAULT 0,
  FOREIGN KEY (model_id) REFERENCES ai_models(model_id) ON DELETE SET NULL
);

-- 4. Traffic_Intersections --------------------------------------------
CREATE TABLE traffic_intersections (
  intersection_id INT AUTO_INCREMENT PRIMARY KEY,
  name            VARCHAR(100) NOT NULL UNIQUE,
  latitude        DECIMAL(9,6) NOT NULL,
  longitude       DECIMAL(9,6) NOT NULL,
  num_roads       TINYINT      NOT NULL DEFAULT 4,
  edge_node_id    VARCHAR(10),
  status          ENUM('ACTIVE','MAINTENANCE') NOT NULL DEFAULT 'ACTIVE',
  FOREIGN KEY (edge_node_id) REFERENCES edge_nodes(node_id) ON DELETE SET NULL
);

-- 5. Traffic_Signals (one row per road approach) ----------------------
CREATE TABLE traffic_signals (
  signal_id       INT AUTO_INCREMENT PRIMARY KEY,
  intersection_id INT NOT NULL,
  road_name       VARCHAR(20) NOT NULL,
  mode            ENUM('FIXED','ADAPTIVE','MANUAL','EMERGENCY') NOT NULL DEFAULT 'ADAPTIVE',
  green_sec       INT NOT NULL DEFAULT 30,
  yellow_sec      INT NOT NULL DEFAULT 4,
  red_sec         INT NOT NULL DEFAULT 90,
  current_state   ENUM('RED','YELLOW','GREEN') NOT NULL DEFAULT 'RED',
  updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE (intersection_id, road_name),
  FOREIGN KEY (intersection_id) REFERENCES traffic_intersections(intersection_id) ON DELETE CASCADE
);

-- 6. IoT_Sensors ------------------------------------------------------
CREATE TABLE iot_sensors (
  sensor_id       INT AUTO_INCREMENT PRIMARY KEY,
  intersection_id INT NOT NULL,
  sensor_type     ENUM('CAMERA','LOOP_DETECTOR','RADAR','AIR_QUALITY','RAIN') NOT NULL,
  status          ENUM('WORKING','FAULTY') NOT NULL DEFAULT 'WORKING',
  installed_on    DATE NOT NULL,
  FOREIGN KEY (intersection_id) REFERENCES traffic_intersections(intersection_id) ON DELETE CASCADE
);

-- 7. AI_Detections ----------------------------------------------------
CREATE TABLE ai_detections (
  detection_id    BIGINT AUTO_INCREMENT PRIMARY KEY,
  node_id         VARCHAR(10) NOT NULL,
  intersection_id INT NOT NULL,
  camera_id       VARCHAR(20) NOT NULL,
  detection_type  ENUM('VEHICLE','PEDESTRIAN','EMERGENCY','VIOLATION') NOT NULL,
  object_class    VARCHAR(40) NOT NULL,
  confidence      DECIMAL(4,3) NOT NULL,
  image_ref       VARCHAR(120),
  detected_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX (detected_at),
  FOREIGN KEY (node_id) REFERENCES edge_nodes(node_id) ON DELETE CASCADE,
  FOREIGN KEY (intersection_id) REFERENCES traffic_intersections(intersection_id) ON DELETE CASCADE
);

-- 8. Vehicle_Count ----------------------------------------------------
CREATE TABLE vehicle_count (
  count_id        BIGINT AUTO_INCREMENT PRIMARY KEY,
  intersection_id INT NOT NULL,
  road_name       VARCHAR(20) NOT NULL,
  cars INT NOT NULL, bikes INT NOT NULL, buses INT NOT NULL, trucks INT NOT NULL,
  total           INT NOT NULL,
  recorded_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX (recorded_at),
  FOREIGN KEY (intersection_id) REFERENCES traffic_intersections(intersection_id) ON DELETE CASCADE
);

-- 9. Traffic_Density --------------------------------------------------
CREATE TABLE traffic_density (
  density_id       BIGINT AUTO_INCREMENT PRIMARY KEY,
  intersection_id  INT NOT NULL,
  avg_speed        DECIMAL(5,1) NOT NULL,     -- km/h
  queue_length     INT NOT NULL,              -- vehicles waiting
  occupancy        DECIMAL(5,1) NOT NULL,     -- % of road occupied
  congestion_level ENUM('GREEN','YELLOW','ORANGE','RED') NOT NULL,
  predicted_level  ENUM('GREEN','YELLOW','ORANGE','RED') NOT NULL,
  signal_mode      ENUM('FIXED','ADAPTIVE','MANUAL','EMERGENCY') NOT NULL,
  recorded_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX (intersection_id, recorded_at),
  FOREIGN KEY (intersection_id) REFERENCES traffic_intersections(intersection_id) ON DELETE CASCADE
);

-- 10. Emergency_Vehicles ----------------------------------------------
CREATE TABLE emergency_vehicles (
  vehicle_id     INT AUTO_INCREMENT PRIMARY KEY,
  vehicle_number VARCHAR(20) NOT NULL UNIQUE,
  vehicle_type   ENUM('AMBULANCE','FIRE_ENGINE','POLICE') NOT NULL,
  agency         VARCHAR(80) NOT NULL,
  status         ENUM('AVAILABLE','ON_DUTY') NOT NULL DEFAULT 'AVAILABLE'
);

-- 11. Signal_Priority (emergency overrides) ----------------------------
CREATE TABLE signal_priority (
  priority_id     INT AUTO_INCREMENT PRIMARY KEY,
  vehicle_id      INT,
  intersection_id INT NOT NULL,
  source          ENUM('AI_CAMERA','CONSOLE') NOT NULL,
  route           VARCHAR(255),
  requested_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  granted_at      TIMESTAMP NULL,
  restored_at     TIMESTAMP NULL,
  response_ms     INT,
  FOREIGN KEY (vehicle_id) REFERENCES emergency_vehicles(vehicle_id) ON DELETE SET NULL,
  FOREIGN KEY (intersection_id) REFERENCES traffic_intersections(intersection_id) ON DELETE CASCADE
);

-- 12. Parking_Locations -----------------------------------------------
CREATE TABLE parking_locations (
  parking_id      INT AUTO_INCREMENT PRIMARY KEY,
  name            VARCHAR(100) NOT NULL,
  intersection_id INT,
  total_slots     INT NOT NULL,
  ev_slots        INT NOT NULL DEFAULT 0,
  rate_per_hour   DECIMAL(6,2) NOT NULL,
  FOREIGN KEY (intersection_id) REFERENCES traffic_intersections(intersection_id) ON DELETE SET NULL
);

-- 13. Parking_Status (latest occupancy, one row per location) ---------
CREATE TABLE parking_status (
  parking_id  INT PRIMARY KEY,
  occupied    INT NOT NULL DEFAULT 0,
  reserved    INT NOT NULL DEFAULT 0,
  ev_occupied INT NOT NULL DEFAULT 0,
  updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (parking_id) REFERENCES parking_locations(parking_id) ON DELETE CASCADE
);

-- 14. Traffic_Violations ----------------------------------------------
CREATE TABLE traffic_violations (
  violation_id    BIGINT AUTO_INCREMENT PRIMARY KEY,
  intersection_id INT NOT NULL,
  violation_type  ENUM('SIGNAL_JUMP','SPEEDING','WRONG_LANE','ILLEGAL_PARKING','NO_HELMET','NO_SEATBELT') NOT NULL,
  vehicle_number  VARCHAR(20) NOT NULL,
  image_ref       VARCHAR(120),
  fine_amount     DECIMAL(8,2) NOT NULL,
  confidence      DECIMAL(4,3),               -- NULL when entered manually
  source          ENUM('AI','MANUAL') NOT NULL DEFAULT 'AI',
  verification    ENUM('PENDING','VERIFIED','REJECTED') NOT NULL DEFAULT 'PENDING',
  verified_by     VARCHAR(50),
  detected_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (intersection_id) REFERENCES traffic_intersections(intersection_id) ON DELETE CASCADE
);

-- 15. Digital_Signboards ----------------------------------------------
CREATE TABLE digital_signboards (
  board_id        INT AUTO_INCREMENT PRIMARY KEY,
  intersection_id INT,
  location        VARCHAR(100) NOT NULL,
  message_type    ENUM('INFO','CONGESTION','ROAD_CLOSURE','DIVERSION','WEATHER','EMERGENCY') NOT NULL DEFAULT 'INFO',
  message         VARCHAR(200) NOT NULL,
  auto_generated  BOOLEAN NOT NULL DEFAULT FALSE,
  updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (intersection_id) REFERENCES traffic_intersections(intersection_id) ON DELETE SET NULL
);

-- 16. Incident_Reports ------------------------------------------------
CREATE TABLE incident_reports (
  incident_id     INT AUTO_INCREMENT PRIMARY KEY,
  intersection_id INT,
  incident_type   ENUM('ACCIDENT','BREAKDOWN','ROAD_BLOCK','SIGNAL_FAULT','EDGE_NODE_FAILURE') NOT NULL,
  description     VARCHAR(255) NOT NULL,
  status          ENUM('OPEN','IN_PROGRESS','RESOLVED') NOT NULL DEFAULT 'OPEN',
  reported_by     VARCHAR(50) NOT NULL,
  reported_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  resolved_at     TIMESTAMP NULL,
  FOREIGN KEY (intersection_id) REFERENCES traffic_intersections(intersection_id) ON DELETE SET NULL
);

-- 17. Traffic_Analytics (hourly aggregates) ---------------------------
CREATE TABLE traffic_analytics (
  analytics_id    INT AUTO_INCREMENT PRIMARY KEY,
  intersection_id INT NOT NULL,
  stat_date       DATE NOT NULL,
  stat_hour       TINYINT NOT NULL,
  total_vehicles  INT NOT NULL,
  avg_occupancy   DECIMAL(5,1) NOT NULL,
  avg_speed       DECIMAL(5,1) NOT NULL,
  UNIQUE (intersection_id, stat_date, stat_hour),
  FOREIGN KEY (intersection_id) REFERENCES traffic_intersections(intersection_id) ON DELETE CASCADE
);

-- 18. Login_Log -------------------------------------------------------
CREATE TABLE login_log (
  log_id    BIGINT AUTO_INCREMENT PRIMARY KEY,
  username  VARCHAR(50) NOT NULL,
  action    ENUM('LOGIN','LOGOUT','FAILED') NOT NULL,
  channel   ENUM('DESKTOP','WEB') NOT NULL,
  logged_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 19. Audit_Log -------------------------------------------------------
CREATE TABLE audit_log (
  audit_id   BIGINT AUTO_INCREMENT PRIMARY KEY,
  username   VARCHAR(50) NOT NULL,
  action     VARCHAR(60) NOT NULL,
  details    VARCHAR(255),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- =====================================================================
-- Demo data
-- =====================================================================
INSERT INTO users (username, password_hash, full_name, role) VALUES
 ('admin',     SHA2('admin123',256),     'Traffic Administrator', 'ADMIN'),
 ('officer',   SHA2('officer123',256),   'Traffic Police Officer','POLICE'),
 ('operator',  SHA2('operator123',256),  'City Operator',         'OPERATOR'),
 ('emergency', SHA2('emergency123',256), 'Emergency Control Room','EMERGENCY'),
 ('engineer',  SHA2('engineer123',256),  'Maintenance Engineer',  'MAINTENANCE'),
 ('aiengineer',SHA2('ai123',256),        'AI / Edge Engineer',    'AI_ENGINEER');

INSERT INTO ai_models (model_name, version, task, accuracy, deployed_on) VALUES
 ('YOLOv8n-Vehicle', '1.1', 'Vehicle detection & counting', 89.80, '2026-06-01'),
 ('YOLOv8n-Vehicle', '1.2', 'Vehicle detection & counting', 91.50, '2026-09-15'),
 ('SafetyNet',       '1.0', 'Helmet / seat-belt violations', 87.20, '2026-08-10'),
 ('SirenNet',        '2.1', 'Emergency vehicle recognition', 94.00, '2026-09-01');

INSERT INTO edge_nodes (node_id, device_type, ip_address, model_id) VALUES
 ('EN-01','Jetson Nano',    '10.10.1.11', 2),
 ('EN-02','Raspberry Pi 4', '10.10.1.12', 2),
 ('EN-03','Jetson Nano',    '10.10.1.13', 2),
 ('EN-04','Raspberry Pi 4', '10.10.1.14', 1),
 ('EN-05','Jetson Nano',    '10.10.1.15', 2),
 ('EN-06','Raspberry Pi 4', '10.10.1.16', 2),
 ('EN-07','Jetson Nano',    '10.10.1.17', 2),
 ('EN-08','Raspberry Pi 4', '10.10.1.18', 1);

INSERT INTO traffic_intersections (name, latitude, longitude, num_roads, edge_node_id) VALUES
 ('Silk Board Junction',     12.917200, 77.622800, 4, 'EN-01'),
 ('Hebbal Flyover',          13.035800, 77.597000, 4, 'EN-02'),
 ('KR Puram',                13.007500, 77.695000, 4, 'EN-03'),
 ('Marathahalli Bridge',     12.956900, 77.701100, 4, 'EN-04'),
 ('Electronic City',         12.845200, 77.660200, 4, 'EN-05'),
 ('Trinity Circle',          12.973000, 77.617000, 4, 'EN-06'),
 ('Majestic',                12.976700, 77.571300, 4, 'EN-07'),
 ('Sony World Koramangala',  12.937000, 77.626700, 4, 'EN-08');

INSERT INTO traffic_signals (intersection_id, road_name)
SELECT i.intersection_id, r.road
FROM traffic_intersections i
CROSS JOIN (SELECT 'North' road UNION ALL SELECT 'South' UNION ALL SELECT 'East' UNION ALL SELECT 'West') r;

-- Two junctions start on old-style FIXED timing so you can compare them with ADAPTIVE AI timing
UPDATE traffic_signals SET mode = 'FIXED' WHERE intersection_id IN (2, 6);

INSERT INTO iot_sensors (intersection_id, sensor_type, installed_on)
SELECT i.intersection_id, s.t, '2026-05-01'
FROM traffic_intersections i
CROSS JOIN (SELECT 'CAMERA' t UNION ALL SELECT 'LOOP_DETECTOR' UNION ALL SELECT 'AIR_QUALITY') s;

INSERT INTO emergency_vehicles (vehicle_number, vehicle_type, agency) VALUES
 ('KA01AM108','AMBULANCE','Victoria Hospital'),
 ('KA05AM211','AMBULANCE','St. John''s Hospital'),
 ('KA03FE101','FIRE_ENGINE','Karnataka Fire Services'),
 ('KA01PL100','POLICE','Bengaluru Traffic Police');

INSERT INTO parking_locations (name, intersection_id, total_slots, ev_slots, rate_per_hour) VALUES
 ('Silk Board Multi-level Parking', 1, 200, 20, 40.00),
 ('Majestic Bus Stand Parking',     7, 350, 30, 30.00),
 ('Trinity Metro Parking',          6, 120, 10, 50.00),
 ('Marathahalli Mall Parking',      4, 250, 25, 60.00);

INSERT INTO parking_status (parking_id, occupied, reserved, ev_occupied) VALUES
 (1, 120, 10, 6), (2, 280, 15, 12), (3, 60, 5, 3), (4, 150, 20, 10);

INSERT INTO digital_signboards (intersection_id, location, message_type, message)
SELECT intersection_id, CONCAT(name, ' - VMS Board'), 'INFO', 'Drive safely. Follow lane discipline.'
FROM traffic_intersections;

INSERT INTO incident_reports (intersection_id, incident_type, description, status, reported_by) VALUES
 (1, 'BREAKDOWN',    'BMTC bus breakdown on South approach', 'RESOLVED', 'officer'),
 (3, 'SIGNAL_FAULT', 'East signal head flickering',          'OPEN',     'engineer');
