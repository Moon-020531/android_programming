package com.cookandroid.project13_1;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.MapFragment;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.GroundOverlay;
import com.google.android.gms.maps.model.GroundOverlayOptions;
import com.google.android.gms.maps.model.LatLng;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements OnMapReadyCallback {
    GoogleMap gMap;
    MapFragment mapFrag;
    GroundOverlayOptions videoMark;

    // 추가: 생성된 오버레이(CCTV 마크)들을 저장할 리스트
    List<GroundOverlay> overlayList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setTitle("연습문제13-7");

        mapFrag = (MapFragment) getFragmentManager().findFragmentById(R.id.map);
        mapFrag.getMapAsync(this);
    }

    @Override
    public void onMapReady(GoogleMap map) {
        gMap = map;
        gMap.setMapType(GoogleMap.MAP_TYPE_SATELLITE);
        gMap.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(37.568256, 126.897240), 13));
        gMap.getUiSettings().setZoomControlsEnabled(true);

        gMap.setOnMapClickListener(new GoogleMap.OnMapClickListener(){
            @Override
            public void onMapClick(LatLng point) {
                videoMark = new GroundOverlayOptions()
                        .image(BitmapDescriptorFactory.fromResource(R.drawable.presence_video_busy))
                        .position(point, 400f, 400f);

                // 추가: 지도에 오버레이를 추가하고, 반환된 객체를 리스트에 저장
                GroundOverlay overlay = gMap.addGroundOverlay(videoMark);
                overlayList.add(overlay);
            }
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        super.onCreateOptionsMenu(menu);
        menu.add(0, 1, 0, "위성지도");
        menu.add(0, 2, 0, "일반지도");
        menu.add(0, 3, 0, "바로전 CCTV 지우기");
        menu.add(0, 4, 0, "모든 CCTV 지우기"); // 수정: 메뉴 ID를 3에서 4로 변경

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case 1:
                gMap.setMapType(GoogleMap.MAP_TYPE_HYBRID);
                return true;
            case 2:
                gMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);
                return true;
            case 3: // 바로전 CCTV 지우기
                if (!overlayList.isEmpty()) {
                    // 리스트의 마지막 인덱스를 찾아 지도에서 제거하고 리스트에서도 삭제
                    int lastIndex = overlayList.size() - 1;
                    overlayList.get(lastIndex).remove(); // 지도에서 제거
                    overlayList.remove(lastIndex);       // 리스트에서 제거
                } else {
                    Toast.makeText(this, "지울 CCTV가 없습니다.", Toast.LENGTH_SHORT).show();
                }
                return true;
            case 4: // 모든 CCTV 지우기
                // 리스트에 있는 모든 오버레이를 지도에서 제거
                for (GroundOverlay overlay : overlayList) {
                    overlay.remove();
                }
                overlayList.clear(); // 리스트 비우기
                return true;
        }
        return false;
    }
}