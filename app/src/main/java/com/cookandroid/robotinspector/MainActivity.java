package com.cookandroid.robotinspector;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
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
        Button btnShowMap = findViewById(R.id.btnShowMap);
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

        // TODO ⑧: 배터리 LOW 브로드캐스트 수신 시
        batteryReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                android.util.Log.w("로봇배터리", "배터리 브로드캐스트 수신 — DB 조회 시작");

                try {
                    RobotDBHelper dbHelper = new RobotDBHelper(context);
                    List<Robot> lowRobots = dbHelper.getLowBatteryRobots(20);

                    StringBuilder msg = new StringBuilder();
                    if (lowRobots.isEmpty()) {
                        msg.append("폰 배터리가 부족합니다. 현재 점검 필요 로봇 없음.");
                    } else {
                        msg.append("폰 배터리 부족 + 점검 필요 로봇 ")
                                .append(lowRobots.size()).append("대\n");
                        for (Robot r : lowRobots) {
                            msg.append("- ").append(r.getName())
                                    .append(" (배터리 ").append(r.getBattery()).append("%)\n");
                        }
                    }
                    Intent svc = new Intent(context, AlertService.class);
                    svc.putExtra("title", "배터리 경고");
                    svc.putExtra("message", msg.toString());
                    context.startService(svc);

                } catch (IOException e) {
                    e.printStackTrace();
                    android.util.Log.e("로봇배터리", "DB 조회 실패", e);
                }
            }
        };

        android.content.IntentFilter filter = new android.content.IntentFilter();
        filter.addAction(Intent.ACTION_BATTERY_LOW); // 배터리가 15% 이하로 떨어질 때
        filter.addAction(Intent.ACTION_BATTERY_CHANGED); // ★ 테스트용: 배터리 잔량이 바뀔 때마다 수신
        registerReceiver(batteryReceiver, filter);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (batteryReceiver != null) {
            // ★ 앱 튕김 방지용 안전 코드 적용
            try {
                unregisterReceiver(batteryReceiver);
                android.util.Log.i("로봇배터리", "BroadcastReceiver 해제 성공");
            } catch (IllegalArgumentException e) {
                android.util.Log.e("로봇배터리", "리시버 해제 중 에러 무시됨", e);
            } finally {
                batteryReceiver = null;
            }
        }
    }
}