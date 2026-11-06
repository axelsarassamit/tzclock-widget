#!/usr/bin/env python3
"""Generate adaptive grid layouts for the wide widget so the row/column count
matches the zone count and the main clock scales to the available space.

  widget_wide_4x2.xml        -> BIG centered main + 2col x1row  (filled 1-2)
  widget_wide_4x2_2row.xml   -> small corner main + 2col x2row  (filled 3)
  widget_wide_4x2_4col.xml   -> small corner main + 4col x1row  (filled 4)
  widget_wide_4x2_4col2.xml  -> small corner main + 4col x2row  (filled 5-6)
"""
import os

OUT = os.path.join(os.path.dirname(__file__), "..",
                   "app", "src", "main", "res", "layout")

CITIES = ["Tokyo", "London", "New York", "Sydney", "Dubai", "Los Angeles"]

ROOT_OPEN = '''<?xml version="1.0" encoding="utf-8"?>
<RelativeLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/widgetRoot"
    android:layout_width="match_parent" android:layout_height="match_parent"
    android:background="@drawable/widget_bg_midnight" android:padding="@dimen/widget_padding">
'''

# Compact main block: big-ish time top-left, city/day stacked to its right.
MAIN_SMALL = '''    <TextView android:id="@+id/mainTime"
        android:layout_width="wrap_content" android:layout_height="wrap_content"
        android:layout_alignParentStart="true" android:layout_alignParentTop="true"
        android:textColor="@color/accent" android:textSize="@dimen/main_time_size"
        android:fontFamily="monospace" android:textStyle="bold"
        android:letterSpacing="0.02" android:text="00:00" />
    <TextView android:id="@+id/mainCity"
        android:layout_width="wrap_content" android:layout_height="wrap_content"
        android:layout_toEndOf="@id/mainTime" android:layout_alignTop="@id/mainTime"
        android:layout_marginStart="10dp" android:textColor="@color/text_primary"
        android:textSize="@dimen/label_size" android:textStyle="bold" android:text="Local" />
    <TextView android:id="@+id/mainDay"
        android:layout_width="wrap_content" android:layout_height="wrap_content"
        android:layout_toEndOf="@id/mainTime" android:layout_below="@id/mainCity"
        android:layout_marginStart="10dp" android:textColor="@color/text_muted"
        android:textSize="@dimen/sec_label_size" android:text="MON" />
    <FrameLayout android:id="@+id/dividerMain"
        android:layout_width="match_parent" android:layout_height="1dp"
        android:layout_below="@id/mainTime" android:layout_marginTop="2dp"
        android:layout_marginBottom="2dp" android:background="@color/divider" />
'''

# Hero main block: large, horizontally centered, city/day centered beneath.
MAIN_BIG = '''    <TextView android:id="@+id/mainTime"
        android:layout_width="wrap_content" android:layout_height="wrap_content"
        android:layout_centerHorizontal="true" android:layout_alignParentTop="true"
        android:layout_marginTop="6dp"
        android:textColor="@color/accent" android:textSize="52sp"
        android:fontFamily="monospace" android:textStyle="bold"
        android:letterSpacing="0.02" android:text="00:00" />
    <TextView android:id="@+id/mainCity"
        android:layout_width="wrap_content" android:layout_height="wrap_content"
        android:layout_below="@id/mainTime" android:layout_centerHorizontal="true"
        android:layout_marginTop="2dp" android:textColor="@color/text_primary"
        android:textSize="@dimen/label_size" android:textStyle="bold" android:text="Local" />
    <TextView android:id="@+id/mainDay"
        android:layout_width="wrap_content" android:layout_height="wrap_content"
        android:layout_below="@id/mainCity" android:layout_centerHorizontal="true"
        android:textColor="@color/text_muted"
        android:textSize="@dimen/sec_label_size" android:text="MON" />
    <FrameLayout android:id="@+id/dividerMain"
        android:layout_width="match_parent" android:layout_height="1dp"
        android:layout_below="@id/mainDay" android:layout_marginTop="4dp"
        android:layout_marginBottom="2dp" android:background="@color/divider" />
'''


def cell(i, time_sp, visible, span):
    vis = "" if visible else '\n            android:visibility="gone"'
    spanattr = f' android:layout_columnSpan="{span}"' if span > 1 else ""
    return f'''        <RelativeLayout android:id="@+id/secRow{i}"
            android:layout_width="0dp" android:layout_height="0dp"
            android:layout_columnWeight="1" android:layout_rowWeight="1"{spanattr}
            android:layout_marginTop="2dp" android:padding="3dp"{vis}>
            <TextView android:id="@+id/sec{i}Time"
                android:layout_width="wrap_content" android:layout_height="wrap_content"
                android:layout_centerInParent="true" android:fontFamily="monospace"
                android:textColor="@color/text_primary" android:textSize="{time_sp}sp"
                android:text="00:00" />
            <TextView android:id="@+id/sec{i}Label"
                android:layout_width="wrap_content" android:layout_height="wrap_content"
                android:layout_above="@id/sec{i}Time" android:layout_centerHorizontal="true"
                android:maxLines="1" android:ellipsize="end"
                android:textColor="@color/text_muted" android:textSize="@dimen/sec_label_size"
                android:text="{CITIES[i-1]}" />
        </RelativeLayout>
'''


def layout(fname, cols, rows, cells, time_sp, main, spans=None):
    body = "".join(
        cell(i, time_sp, i <= 2, (spans or {}).get(i, 1)) for i in range(1, cells + 1)
    )
    xml = (
        ROOT_OPEN + "\n" + main +
        f'''    <GridLayout android:id="@+id/secGrid"
        android:layout_width="match_parent" android:layout_height="match_parent"
        android:layout_below="@id/dividerMain" android:layout_alignParentBottom="true"
        android:useDefaultMargins="false"
        android:columnCount="{cols}" android:rowCount="{rows}">

{body}    </GridLayout>
</RelativeLayout>
'''
    )
    path = os.path.join(OUT, fname)
    with open(path, "w", encoding="utf-8") as f:
        f.write(xml)
    print("wrote", path)


def main():
    os.makedirs(OUT, exist_ok=True)
    layout("widget_wide_4x2.xml", 2, 1, 2, 22, MAIN_BIG)
    layout("widget_wide_4x2_2row.xml", 2, 2, 4, 20, MAIN_SMALL)
    layout("widget_wide_4x2_4col.xml", 4, 1, 4, 17, MAIN_SMALL)
    layout("widget_wide_4x2_4col2.xml", 4, 2, 6, 16, MAIN_SMALL, spans={5: 2, 6: 2})


if __name__ == "__main__":
    main()
