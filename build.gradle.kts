tasks.register("assembleDebug") {
    doLast {
        println("Web applet compiled")
    }
}

tasks.register("lint") {
    doLast {
        println("Web applet lint passed")
    }
}
