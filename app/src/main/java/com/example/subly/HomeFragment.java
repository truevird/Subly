package com.example.subly;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {
    public HomeFragment(){

    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.home_fragment,container,false);
        DBHelper dbHelper = new DBHelper(requireContext());
        List<Subscription> data = dbHelper.getAllSubscriptions();

        RecyclerviewAdapter1 adapter1 = new RecyclerviewAdapter1(requireContext(),data);
        RecyclerView recyclerView1 = view.findViewById(R.id.recyclerview1);
        recyclerView1.setLayoutManager(new GridLayoutManager(requireContext(),1));
        recyclerView1.setAdapter(adapter1);
        adapter1.setmClickListener(new RecyclerviewAdapter1.ItemClickListener() {
            @Override
            public void onItemClick(View view, int position) {
                Toast.makeText(requireContext(),"item: "+position,Toast.LENGTH_SHORT).show();
            }

        });
        RecyclerviewAdapter2 adapter2 = new RecyclerviewAdapter2(requireContext(),data);
        RecyclerView recyclerView2 = view.findViewById(R.id.recyclerview2);
        recyclerView2.setLayoutManager(new GridLayoutManager(requireContext(),1));
        recyclerView2.setAdapter(adapter2);
        adapter2.setmClickListener(new RecyclerviewAdapter2.ItemClickListener() {
            @Override
            public void onItemClick(View view, int position) {
                Toast.makeText(requireContext(),"item: "+position,Toast.LENGTH_SHORT).show();
            }
        });
        View rv2 = view.findViewById(R.id.rv2);
        TextView more = view.findViewById(R.id.viewmore);
        more.setOnClickListener(v -> {
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) rv2.getLayoutParams();
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            rv2.setLayoutParams(params);
            more.setText("");


        });
        return view;
    }
}
