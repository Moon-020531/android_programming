package com.cookandroid.project8_1;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

public class MainActivity extends AppCompatActivity {

    DatePicker dp;
    EditText edtDiary;
    Button btnWrite;
    String diaryDate;

    myDBHelper myHelper;
    SQLiteDatabase sqlDB;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setTitle("간단 일기장 (DB 버전)");

        dp = (DatePicker) findViewById(R.id.datePicker1);
        edtDiary = (EditText) findViewById(R.id.edtDiary);
        btnWrite = (Button) findViewById(R.id.btnWrite);

        myHelper = new myDBHelper(this); // DB 헬퍼 초기화

        Calendar cal = Calendar.getInstance();
        int cYear = cal.get(Calendar.YEAR);
        int cMonth = cal.get(Calendar.MONTH);
        int cDay = cal.get(Calendar.DAY_OF_MONTH);

        // 오늘 날짜로 키 생성 (예: 2026_5_18)
        diaryDate = Integer.toString(cYear) + "_" + Integer.toString(cMonth + 1) + "_" + Integer.toString(cDay);
        String str = readDiary(diaryDate); // 앱 시작 시 바로 DB 조회
        edtDiary.setText(str);
        btnWrite.setEnabled(true);

        dp.init(cYear, cMonth, cDay, new DatePicker.OnDateChangedListener() {
            @Override
            public void onDateChanged(DatePicker view, int year, int monthOfYear, int dayOfMonth) {
                diaryDate = Integer.toString(year) + "_" + Integer.toString(monthOfYear + 1) + "_" + Integer.toString(dayOfMonth);
                String str = readDiary(diaryDate);
                edtDiary.setText(str);
                btnWrite.setEnabled(true);
            }
        });

        // 저장/수정 버튼
        btnWrite.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sqlDB = myHelper.getWritableDatabase();

                String content = edtDiary.getText().toString().replace("'", "''");

                if (btnWrite.getText().toString().equals("새로저장")) {
                    // 데이터가 없던 날짜면 INSERT
                    sqlDB.execSQL("INSERT INTO myDiary VALUES ('" + diaryDate + "', '" + content + "');");
                    Toast.makeText(getApplicationContext(), "저장됨", Toast.LENGTH_SHORT).show();
                    btnWrite.setText("수정하기");
                } else {
                    // 이미 데이터가 있는 날짜면 UPDATE
                    sqlDB.execSQL("UPDATE myDiary SET content = '" + content + "' WHERE diaryDate = '" + diaryDate + "';");
                    Toast.makeText(getApplicationContext(), "수정됨", Toast.LENGTH_SHORT).show();
                }
                sqlDB.close();
            }
        });
    }

    // 파일 읽기 대신 DB에서 일기 내용 조회
    String readDiary(String date) {
        String diaryStr = null;
        sqlDB = myHelper.getReadableDatabase();
        Cursor cursor;

        // 해당 날짜를 조건으로 검색
        cursor = sqlDB.rawQuery("SELECT content FROM myDiary WHERE diaryDate = '" + date + "';", null);

        if (cursor.moveToFirst()) {
            // 조회가 되면 내용 반환 및 수정 모드로 변경
            diaryStr = cursor.getString(0);
            btnWrite.setText("수정하기");
        } else {
            // 조회가 안 되면 빈칸 처리 및 새 일기 모드로 변경
            edtDiary.setHint("일기 없음");
            btnWrite.setText("새로저장");
        }

        cursor.close();
        sqlDB.close();

        return diaryStr;
    }

    // 내부 클래스: SQLiteOpenHelper
    public class myDBHelper extends SQLiteOpenHelper {
        public myDBHelper(Context context) {
            super(context, "myDB", null, 1);
        }

        @Override
        public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE myDiary (diaryDate CHAR(10) PRIMARY KEY, content VARCHAR(500));");
        }
        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            db.execSQL("DROP TABLE IF EXISTS myDiary;");
            onCreate(db);
        }
    }
}