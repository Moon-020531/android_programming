package com.cookandroid.robotinspector;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.cookandroid.robotinspector.db.RobotDBHelper;
import com.cookandroid.robotinspector.model.Robot;
import com.cookandroid.robotinspector.service.AlertService;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private ActivityResultLauncher<Intent> detailLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        Log.i("로봇목록", "detailLauncher 콜백 resultCode=" + result.getResultCode());
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            String savedName = result.getData().getStringExtra("saved_robot_name");
                            Log.d("로봇목록", "저장 완료된 로봇: " + savedName);
                            Toast.makeText(getApplicationContext(),
                                    savedName + " 점검 기록 저장 완료", Toast.LENGTH_SHORT).show();
                        } else {
                            Log.w("로봇목록", "메모 저장 없이 복귀 (취소 또는 실패)");
                        }
                    });
    private BroadcastReceiver batteryReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setTitle("로봇 점검 일지");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
            }
        }
        ListView listView = findViewById(R.id.listViewRobots);
        Button btnShowMap = findViewById(R.id.btnShowMap);    // 중복 변수 하나로 통합 수정
        Button btnAlertTest = findViewById(R.id.btnAlertTest);

        btnShowMap.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, MapActivity.class));
        });

        btnAlertTest.setOnClickListener(v -> {
            Intent svc = new Intent(this, AlertService.class);
            svc.putExtra("title", "테스트 알림");
            svc.putExtra("message", "AlertService가 정상 동작합니다");
            startService(svc);
            Log.i("로봇알림", "startService() 호출 (테스트 버튼)");
        });

        try {
            RobotDBHelper dbHelper = new RobotDBHelper(this);
            List<Robot> robotList = dbHelper.getAllRobots();

            Log.i("로봇목록", "DB에서 로드한 로봇 수: " + robotList.size());

            List<String> displayList = new ArrayList<>();
            for (Robot r : robotList) {
                displayList.add(r.getName() + " | " + r.getStatus() + " | 배터리 " + r.getBattery() + "%");
            }

            ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_list_item_1, displayList);
            listView.setAdapter(adapter);
            Log.i("로봇목록", "ListView 어댑터 바인딩 완료");

            listView.setOnItemClickListener((parent, view, position, id) -> {
                Robot selected = robotList.get(position);
                Log.i("로봇목록", "항목 클릭 position=" + position + " name=" + selected.getName());
                Intent intent = new Intent(MainActivity.this, RobotDetailActivity.class);
                intent.putExtra("robot_id", selected.getId());
                intent.putExtra("robot_name", selected.getName());
                intent.putExtra("robot_status", selected.getStatus());
                intent.putExtra("robot_battery", selected.getBattery());
                detailLauncher.launch(intent);
            });
        } catch (IOException e) {
            e.printStackTrace();
            Log.e("MainActivity", "DB 복사/초기화 실패", e);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // TODO ⑧: BroadcastReceiver 동적 등록 (나중에 구현할 공간)
    }

    @Override
    protected void onPause() {
        super.onPause();
        // TODO ⑧: unregisterReceiver(batteryReceiver) (나중에 구현할 공간)
    }
}