package com.alexkuchar.dogear.tracking;

record Progress(int currentPage, int totalPages) {

    Progress {
        if (currentPage < 0 || currentPage > totalPages) {
            throw TrackingProblems.pageBeyondTotal();
        }
    }

    int percentage() {
        return (int) (currentPage * 100L / totalPages);
    }
}
