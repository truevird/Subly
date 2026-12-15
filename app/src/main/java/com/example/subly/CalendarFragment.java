
package com.example.subly;

import static com.example.subly.MainActivity.getDday;
import static com.example.subly.MainActivity.isActiveSubscription;
import static com.example.subly.MainActivity.isBillingInMonth;
import static com.example.subly.MainActivity.setMonthNextButtonEnabled;

import android.Manifest;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.CalendarContract;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public class CalendarFragment extends Fragment {

    private DBHelper dbHelper;



    private ImageButton nextButton;

    private CalendarFragment_CalendarRecyclerviewAdapter calendarFragmentCalendarRecyclerviewAdapter;
    private CalendarFragment_CalendarScheduleRecyclerviewAdapter scheduleAdapter;

    // 현재 달력 상태
    private YearMonth currentMonth = YearMonth.now();
    private YearMonth now = YearMonth.now();
    private LocalDate selectedDate = LocalDate.now();

    // DB 데이터
    private List<Subscription> subscriptionList = new ArrayList<>();
    private List<PaymentHistory> historyList = new ArrayList<>();

    // 결제 예정 및 기록 날짜
    private Set<LocalDate> plannedDates = new HashSet<>();
    private Set<LocalDate> historyDates = new HashSet<>();



    private static final String PREF_NAME = "SublyCalendar";
    private static final String PREF_CALENDAR_ID = "calendar_id";

    // Subly가 등록한 일정 구분용 문자열
    private static final String EVENT_MARKER = "SUBLY-SYNC-SUBSCRIPTION-ID:";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN);

    // 캘린더 작업을 백그라운드에서 실행
    private final ExecutorService calendarExecutor = Executors.newSingleThreadExecutor();
    private final ActivityResultLauncher<String[]> calendarPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
        boolean readGranted = Boolean.TRUE.equals(result.get(Manifest.permission.READ_CALENDAR));
        boolean writeGranted = Boolean.TRUE.equals(result.get(Manifest.permission.WRITE_CALENDAR));
        if (readGranted && writeGranted) loadCalendarsAndSync();
        else Toast.makeText(requireContext(), "캘린더 권한이 필요합니다.", Toast.LENGTH_SHORT).show();
    });


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.calendar_fragment, container, false);

        RecyclerView calendarRecyclerView = view.findViewById(R.id.calendarRecyclerView);//달력을 보여줄 리사이클러뷰
        RecyclerView scheduleRecyclerView = view.findViewById(R.id.scheduleRecyclerView);//해당 일의 구독목록을 보여줄 리사이클러뷰
        ImageButton prevButton = view.findViewById(R.id.prev2);
        nextButton = view.findViewById(R.id.next2);
        TextView syncCalendarButton = view.findViewById(R.id.syncCalendar);
        dbHelper = new DBHelper(requireContext());


        // 달력 어댑터 선언 및 클릭시 동작 설정
        calendarFragmentCalendarRecyclerviewAdapter = new CalendarFragment_CalendarRecyclerviewAdapter(v -> {

            // 클릭한 View에 저장된 날짜 가져오기
            LocalDate date = (LocalDate) v.getTag();
            // 선택 날짜 변경
            selectedDate = date;
            // 달력 선택 표시 갱신
            calendarFragmentCalendarRecyclerviewAdapter.setSelectedDate(date);
            // 선택 날짜 정보 갱신
            updateSelectedDate();
            // 해당 날짜의 결제 내역 갱신
            updateScheduleList();
        });

        calendarRecyclerView.setLayoutManager(new GridLayoutManager(requireContext(), 7));
        calendarRecyclerView.setAdapter(calendarFragmentCalendarRecyclerviewAdapter);

        // 결제 내역 어댑터
        scheduleAdapter = new CalendarFragment_CalendarScheduleRecyclerviewAdapter();
        scheduleAdapter.setClickListener(v -> {
            Object item = v.getTag();
            if (item instanceof Subscription) {
                Subscription subscription = (Subscription) item;
                Toast.makeText(requireContext(),subscription.getName() + " - 결제 예정", Toast.LENGTH_SHORT).show();

            } else if (item instanceof PaymentHistory) {
                PaymentHistory history = (PaymentHistory) item;
                Toast.makeText(requireContext(),history.getSubscriptionName() + " - 결제 완료",Toast.LENGTH_SHORT).show();
            }
        });

        scheduleRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        scheduleRecyclerView.setAdapter(scheduleAdapter);

        setMonthNextButtonEnabled(nextButton, currentMonth.isBefore(YearMonth.now()));

        // 이전 달
        prevButton.setOnClickListener(v -> moveMonth(-1));
        // 다음 달
        nextButton.setOnClickListener(v -> moveMonth(1));

        syncCalendarButton.setOnClickListener(v -> {
            boolean readGranted = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED;
            boolean writeGranted = ContextCompat.checkSelfPermission(requireContext(),Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED;

            if (readGranted && writeGranted) {
                loadCalendarsAndSync();

            } else {
                calendarPermissionLauncher.launch(new String[]{Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR});
            }
        });
        return view;
    }

    // 화면에 다시 진입했을 때 데이터 갱신
    @Override
    public void onResume() {
        super.onResume();
        if (calendarFragmentCalendarRecyclerviewAdapter != null) {
            loadCalendarData();
        }
    }

    // 월 변경
    private void moveMonth(int amount) {
        YearMonth nextMonth = currentMonth.plusMonths(amount);

        if (nextMonth.isAfter(YearMonth.now())) {
            setMonthNextButtonEnabled(nextButton, false);
            return;
        }
        // 기존 선택 날짜 유지
        int day = Math.min(selectedDate.getDayOfMonth(), nextMonth.lengthOfMonth());

        currentMonth = nextMonth;
        selectedDate = currentMonth.atDay(day);
        setMonthNextButtonEnabled(nextButton, currentMonth.isBefore(YearMonth.now()));

        loadCalendarData();
    }




    // 달력 날짜 42칸 생성
    private List<LocalDate> makeCalendarDates() {

        List<LocalDate> dates = new ArrayList<>();

        LocalDate firstDay = currentMonth.atDay(1);

        // 일요일 = 0, 월요일 = 1 ... 토요일 = 6
        int offset = firstDay.getDayOfWeek().getValue() % 7;

        for (int i = 0; i < 42; i++) {
            int day = i - offset + 1;
            if (day < 1 || day > currentMonth.lengthOfMonth()) dates.add(null);
            else dates.add(currentMonth.atDay(day));
        }
        return dates;
    }


    // DB 데이터 조회 및 달력 갱신
    private void loadCalendarData() {
        TextView monthText = requireView().findViewById(R.id.month2);//현재 년/월
        TextView remainAmountLabel = requireView().findViewById(R.id.calLeftLabel);//n월 남은 결제
        TextView remainAmount = requireView().findViewById(R.id.calLeft);//남은 결제 금액
        TextView paidnum = requireView().findViewById(R.id.calDone);//결제완료 건수
        TextView paynum = requireView().findViewById(R.id.calPlanned);//결제 예정 건수

        Set<LocalDate> plannedDates = new HashSet<>();//결재 예정 표시용 해시셋
        Set<LocalDate> historyDates = new HashSet<>();//결제 기록 표시용 해시셋

        int remain = 0;
        int plannednum = 0;

        subscriptionList.clear();
        historyList.clear();
        plannedDates.clear();
        historyDates.clear();


        // 전체 구독 정보
        List<Subscription> allSubscriptions = dbHelper.getAllSubscriptions();

        if (allSubscriptions != null) {
            subscriptionList.addAll(allSubscriptions);
        }


        // 현재 달 시작일과 다음 달 시작일
        String startDate = currentMonth.atDay(1).toString();
        String endDate = currentMonth.plusMonths(1).atDay(1).toString();

        // 해당 월의 결제 기록
        List<PaymentHistory> histories = dbHelper.getPaymentHistories(startDate, endDate);

        if (histories != null) {
            historyList.addAll(histories);
        }

        // 결제 예정 날짜 수집
        for (Subscription item : subscriptionList) {

            if (!isActiveSubscription(item)) {
                continue;
            }
            LocalDate billingDate = LocalDate.parse(item.getBillingDay());

            if (isBillingInMonth(item, currentMonth)) {
                plannedDates.add(billingDate);
                remain += item.getAmount();
                plannednum++;
            }
        }


        // 결제 기록 날짜 수집
        for (PaymentHistory item : historyList) {
            LocalDate paidDate = LocalDate.parse(item.getPaidDate());
            historyDates.add(paidDate);
        }


        // 상단 월 표시
        monthText.setText(currentMonth.getYear() + "년 " + currentMonth.getMonthValue() + "월");
        // 달력 날짜 버튼 갱신
        calendarFragmentCalendarRecyclerviewAdapter.setCalendarData(makeCalendarDates(), plannedDates, historyDates,  selectedDate);
        remainAmountLabel.setText(currentMonth.getMonthValue() + "월 남은 결제");
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.KOREA);
        if(currentMonth.equals(now)==false){
            remainAmount.setText("0");
            paynum.setText("결제 예정 "+0+"건");
            paidnum.setText("결제 완료"+historyList.size()+"건");
        }
        else{
            remainAmount.setText(nf.format(remain));
            paynum.setText("결제 예정 "+plannednum+"건");
            paidnum.setText("결제 완료"+historyList.size()+"건");
        }

        // 선택 날짜 정보 갱신
        updateSelectedDate();
        // 선택 날짜의 결제 내역 갱신
        updateScheduleList();
    }


    // 선택 날짜 정보 표시
    private void updateSelectedDate() {
        TextView selectedDateText = requireView().findViewById(R.id.selectedDate);
        TextView ddayText = requireView().findViewById(R.id.dday2);
        selectedDateText.setText(selectedDate.format(DATE_FORMATTER));
        ddayText.setText(getDday(selectedDate));
    }


    // 선택 날짜의 결제 내역 갱신
    private void updateScheduleList() {
        // 전체 구독 목록, 결제 기록, 선택 날짜 전달
        scheduleAdapter.setData(subscriptionList, historyList, selectedDate);
    }
    private void loadCalendarsAndSync() {//기존 캘린더와 연동하는기능

        ContentResolver resolver = requireContext().getContentResolver();

        List<Long> calendarIds = new ArrayList<>();
        List<String> calendarNames = new ArrayList<>();
        int totalCount = 0;

        String[] projection = {
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                CalendarContract.Calendars.ACCOUNT_NAME,
                CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL
        };

        try (Cursor cursor = resolver.query(CalendarContract.Calendars.CONTENT_URI, projection,null,null,CalendarContract.Calendars.CALENDAR_DISPLAY_NAME + " ASC")) {
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    totalCount++;
                    long id = cursor.getLong(0);
                    String name = cursor.getString(1);
                    String account = cursor.getString(2);
                    int accessLevel = cursor.getInt(3);

                    // 일정 수정 권한이 있는 캘린더만 선택
                    if (accessLevel <CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR) {
                        continue;
                    }
                    calendarIds.add(id);
                    calendarNames.add(name + " (" + account + ")");
                }
            }

        } catch (SecurityException e) {
            Toast.makeText(requireContext(), "캘린더 권한을 확인해 주세요.", Toast.LENGTH_SHORT).show();
            return;
        }

        // 기기에 등록된 캘린더가 없는 경우
        if (totalCount == 0) {
            Toast.makeText(requireContext(), "기기에 등록된 캘린더가 없습니다.", Toast.LENGTH_LONG).show();
            return;
        }

        // 수정 가능한 캘린더가 없는 경우
        if (calendarIds.isEmpty()) {
            Toast.makeText(requireContext(), "일정을 추가할 수 있는 캘린더가 없습니다.", Toast.LENGTH_LONG).show();
            return;
        }

        // 이전에 선택했던 캘린더 확인
        SharedPreferences pref = requireContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        long savedCalendarId = pref.getLong(PREF_CALENDAR_ID, -1);
        // 기존 선택 캘린더가 있으면 바로 동기화
        if (calendarIds.contains(savedCalendarId)) {
            syncToCalendar(savedCalendarId);
            return;
        }

        // 캘린더 선택
        String[] names =  calendarNames.toArray(new String[0]);
        new AlertDialog.Builder(requireContext()).setTitle("동기화할 캘린더 선택").setItems(names, (dialog, which) -> {
            long selectedCalendarId = calendarIds.get(which);
            pref.edit().putLong(PREF_CALENDAR_ID, selectedCalendarId).apply();
            syncToCalendar(selectedCalendarId);
        }).setNegativeButton("취소", null).show();
    }
    private void syncToCalendar(long calendarId) {
        // 현재 DB의 구독 목록 다시 가져오기
        List<Subscription> subscriptions = dbHelper.getAllSubscriptions();
        if (subscriptions == null) {
            Toast.makeText(requireContext(), "구독 정보를 가져오지 못했습니다.", Toast.LENGTH_SHORT).show();
            return;
        }

        List<Subscription> syncList = new ArrayList<>(subscriptions);
        Context context = requireContext().getApplicationContext();
        // 실제 캘린더 작업
        calendarExecutor.execute(() -> {
            try {
                int[] result = syncCalendarEvents(context, calendarId, syncList);
                String message = "동기화 완료\n" + "추가: " + result[0] + "개\n" + "수정: " + result[1] + "개\n" + "삭제: " + result[2] + "개";
                if (result[3] > 0) {
                    message += "\n실패: " + result[3] + "개";
                }
                String finalMessage = message;
                new Handler(Looper.getMainLooper()).post(() -> {
                    Context uiContext = getContext();
                    if (uiContext == null) return;
                    Toast.makeText(uiContext, finalMessage, Toast.LENGTH_LONG).show();
                });

            } catch (Exception e) {

                e.printStackTrace();

                new Handler(Looper.getMainLooper()).post(() -> {
                    Context uiContext = getContext();
                    if (uiContext == null) return;
                    Toast.makeText(uiContext, "캘린더 동기화에 실패했습니다.", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
    private int[] syncCalendarEvents(
            Context context,
            long calendarId,
            List<Subscription> subscriptions) {

        ContentResolver resolver = context.getContentResolver();
        // 기존 Subly 일정
        Map<String, Long> eventMap = new HashMap<>();

        // 중복 일정 ID
        List<Long> duplicateEvents = new ArrayList<>();

        int added = 0;
        int updated = 0;
        int deleted = 0;
        int failed = 0;


        // 1. 기존에 등록한 Subly 일정 조회
        String[] projection = {CalendarContract.Events._ID, CalendarContract.Events.DESCRIPTION};

        String selection = CalendarContract.Events.CALENDAR_ID + "=? AND " + CalendarContract.Events.DESCRIPTION + " LIKE ?";
        String[] selectionArgs = { String.valueOf(calendarId), EVENT_MARKER + "%"};


        try (Cursor cursor = resolver.query(CalendarContract.Events.CONTENT_URI, projection, selection, selectionArgs, null)) {

            if (cursor != null) {
                while (cursor.moveToNext()) {
                    long eventId = cursor.getLong(0);
                    String description = cursor.getString(1);
                    if (description == null || !description.startsWith(EVENT_MARKER)) {
                        continue;
                    }
                    String subscriptionId = description.substring(EVENT_MARKER.length());
                    // 같은 구독의 일정이 중복되어 있으면 나중에 삭제
                    if (eventMap.containsKey(subscriptionId)) {
                        duplicateEvents.add(eventId);
                    } else {
                        eventMap.put(subscriptionId, eventId);
                    }
                }
            }

        }


        // 2. 중복 일정 삭제
        for (Long eventId : duplicateEvents) {
            Uri uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId);
            int rows = resolver.delete(uri, null, null);
            if (rows > 0) {
                deleted++;
            }
        }


        // 3. 현재 활성 구독 정보로 일정 등록 및 수정
        for (Subscription item : subscriptions) {
            if (!isActiveSubscription(item)) {
                continue;
            }

            // Subscription의 실제 ID를 사용
            String subscriptionId = String.valueOf(item.getId());
            LocalDate billingDate;

            try {
                billingDate =LocalDate.parse(item.getBillingDay());
            } catch (Exception e) {
                // 날짜가 잘못된 경우 기존 일정은 유지
                eventMap.remove(subscriptionId);
                failed++;
                continue;
            }
            // 종일 일정의 시작과 종료 시간
            long startMillis = billingDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
            long endMillis =billingDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
            ContentValues values = new ContentValues();

            values.put(CalendarContract.Events.CALENDAR_ID, calendarId);

            values.put(CalendarContract.Events.TITLE,item.getName() + " 결제 예정");

            // Subly에서 생성한 일정임을 구별하는 고유 정보
            values.put(CalendarContract.Events.DESCRIPTION, EVENT_MARKER + subscriptionId);
            values.put(CalendarContract.Events.DTSTART, startMillis);
            values.put(CalendarContract.Events.DTEND,endMillis);
            values.put(CalendarContract.Events.EVENT_TIMEZONE, "UTC");
            values.put(CalendarContract.Events.ALL_DAY, 1);

            // 기존 일정이 있는지 확인
            Long existingEventId = eventMap.remove(subscriptionId);
            if (existingEventId != null) {
                // 기존 일정 수정
                Uri updateUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, existingEventId);

                int rows = resolver.update(updateUri, values, null, null);
                if (rows > 0) {
                    updated++;

                } else {
                    // 기존 일정이 사라졌다면 새로 등록
                    Uri insertUri = resolver.insert(CalendarContract.Events.CONTENT_URI, values);
                    if (insertUri != null) {
                        added++;
                    } else {
                        failed++;
                    }
                }

            } else {
                // 기존 일정이 없으면 새로 등록
                Uri insertUri = resolver.insert(CalendarContract.Events.CONTENT_URI, values);
                if (insertUri != null) {
                    added++;
                } else {
                    failed++;
                }
            }
        }


        // 4. DB에서 삭제되거나 비활성화된 구독의 일정 삭제
        for (Long eventId : eventMap.values()) {
            Uri deleteUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId);

            int rows = resolver.delete(deleteUri, null, null);
            if (rows > 0) {
                deleted++;
            }
        }

        return new int[]{added, updated, deleted, failed};
    }

    @Override
    public void onDestroy() {
        calendarExecutor.shutdown();
        nextButton = null;
        super.onDestroy();
    }

}

