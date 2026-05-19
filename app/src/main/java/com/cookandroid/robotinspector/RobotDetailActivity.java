package com.cookandroid.robotinspector;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.cookandroid.robotinspector.db.RobotDBHelper;

public class RobotDetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_robot_detail);
        setTitle("로봇 상세");
        String name = getIntent().getStringExtra("robot_name");
        String status = getIntent().getStringExtra("robot_status");
        int battery = getIntent().getIntExtra("robot_battery", 0);
        android.util.Log.i("로봇상세", "수신: name=" + name + " status=" + status + " battery=" + battery);
        TextView tvName = findViewById(R.id.tvRobotName);
        TextView tvStatus = findViewById(R.id.tvRobotStatus);
        TextView tvBattery = findViewById(R.id.tvRobotBattery);
        tvName.setText("이름: " + name);
        tvStatus.setText("상태: " + status);
        tvBattery.setText("배터리: " + battery + "%");


        // TODO ③: getIntent().getStringExtra(...) / getIntExtra(...) 로 데이터 받아서 TextView 에 표시
        //   String name = getIntent().getStringExtra("robot_name");
        //   String status = getIntent().getStringExtra("robot_status");
        //   int battery = getIntent().getIntExtra("robot_battery", 0);
        //   int robotId = getIntent().getIntExtra("robot_id", -1);
        //   tvName.setText("이름: " + name); ...

        Button btnSave = findViewById(R.id.btnSave);
        EditText etMemo = findViewById(R.id.etMemo);
        int robotId = getIntent().getIntExtra("robot_id", -1);
        String robotName = getIntent().getStringExtra("robot_name");

        btnSave.setOnClickListener(v -> {
            String memo = etMemo.getText().toString().trim();
            android.util.Log.i("로봇상세", "저장 버튼 클릭 — memo 길이=" + memo.length());

            if (!memo.isEmpty()) {
                try {
                    RobotDBHelper dbHelper = new RobotDBHelper(this);
                    dbHelper.insertInspection(robotId, memo);
                    // MainActivity의 detailLauncher 콜백으로 결과 전달
                    Intent outIntent = new Intent(getApplicationContext(), MainActivity.class);
                    outIntent.putExtra("saved_robot_name", robotName);
                    setResult(RESULT_OK, outIntent);
                    android.util.Log.i("로봇상세", "setResult(RESULT_OK) → finish()");
                    finish();
                } catch (java.io.IOException e) {
                    e.printStackTrace();
                    android.util.Log.e("로봇상세", "DB 연결 실패", e);
                    Toast.makeText(this, "DB 오류로 저장에 실패했습니다.", Toast.LENGTH_SHORT).show();
                }
            } else {
                android.util.Log.w("로봇상세", "빈 메모 — 저장 취소");
                Toast.makeText(this, "메모를 입력하세요", Toast.LENGTH_SHORT).show();
            }
        });

    }
}
