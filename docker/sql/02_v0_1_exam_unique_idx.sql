-- V0 的匿名 UNIQUE 约束已经创建了同列索引。重命名约束会同时重命名该索引。
DO $$
BEGIN
  IF to_regclass('uk_exam_user_date_indicator') IS NULL AND EXISTS (
    SELECT 1 FROM pg_constraint
    WHERE conrelid = 'health_exam_record'::regclass
      AND conname = 'health_exam_record_user_id_exam_date_indicator_name_key'
      AND contype = 'u'
  ) THEN
    ALTER TABLE health_exam_record
      RENAME CONSTRAINT health_exam_record_user_id_exam_date_indicator_name_key
      TO uk_exam_user_date_indicator;
  END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uk_exam_user_date_indicator
    ON health_exam_record (user_id, exam_date, indicator_name);
