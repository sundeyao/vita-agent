BEGIN;

CREATE TABLE IF NOT EXISTS user_health_profile (
  user_id BIGINT PRIMARY KEY,
  nickname TEXT NOT NULL,
  age INT NOT NULL,
  gender TEXT NOT NULL,
  height_cm NUMERIC(5,1) NOT NULL,
  weight_kg NUMERIC(5,1) NOT NULL,
  taboos TEXT NOT NULL DEFAULT '[]',
  daily_calorie_target INT NOT NULL,
  daily_salt_limit_g NUMERIC(4,1) NOT NULL,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS health_exam_record (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES user_health_profile,
  exam_date DATE NOT NULL,
  indicator_name TEXT NOT NULL,
  indicator_value NUMERIC NOT NULL,
  unit TEXT NOT NULL,
  reference_range TEXT NOT NULL,
  status TEXT NOT NULL CHECK (status IN ('NORMAL','HIGH','LOW')),
  UNIQUE (user_id, exam_date, indicator_name)
);

CREATE TABLE IF NOT EXISTS diet_checkin_log (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES user_health_profile,
  checkin_date DATE NOT NULL,
  meal_type TEXT NOT NULL,
  food_desc TEXT NOT NULL,
  calories INT NOT NULL,
  salt_g NUMERIC(4,1) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (user_id, checkin_date, meal_type, food_desc)
);

INSERT INTO user_health_profile
  (user_id, nickname, age, gender, height_cm, weight_kg, taboos, daily_calorie_target, daily_salt_limit_g)
VALUES
  (1001, '林晓', 32, '女', 165, 58, '["乳糖不耐受", "海鲜高嘌呤忌口"]', 1800, 6.0),
  (1002, '陈明', 41, '男', 178, 76, '[]', 2100, 5.0)
ON CONFLICT DO NOTHING;

INSERT INTO health_exam_record
  (user_id, exam_date, indicator_name, indicator_value, unit, reference_range, status)
VALUES
  (1001, DATE '2026-05-18', '甘油三酯', 2.65, 'mmol/L', '<1.70', 'HIGH'),
  (1001, DATE '2026-05-18', '收缩压', 138, 'mmHg', '<120', 'HIGH'),
  (1001, DATE '2026-05-18', '空腹血糖', 5.3, 'mmol/L', '3.9–6.1', 'NORMAL'),
  (1002, DATE '2026-05-18', '总胆固醇', 6.4, 'mmol/L', '<5.2', 'HIGH')
ON CONFLICT DO NOTHING;

INSERT INTO diet_checkin_log (user_id, checkin_date, meal_type, food_desc, calories, salt_g)
VALUES
  (1001, CURRENT_DATE, 'BREAKFAST', '燕麦、鸡蛋、豆浆', 450, 1.2),
  (1001, CURRENT_DATE, 'LUNCH', '米饭、鸡肉、时蔬', 950, 2.6)
ON CONFLICT DO NOTHING;

COMMIT;
