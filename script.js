const video = document.getElementById("bgVideo");
const startScreen = document.getElementById("startScreen");
const heroContent = document.getElementById("heroContent");

// Hide final content initially
heroContent.style.opacity = "0";
heroContent.style.visibility = "hidden";

// Start video with sound after button click
function startExperience() {

    startScreen.style.display = "none";

    video.muted = false;
    video.volume = 1;
    video.currentTime = 0;

    video.play().catch(function(error) {
        console.log("Video playback error:", error);

        startScreen.style.display = "flex";
        alert("Video could not play. Please try again.");
    });
}

// Show title and Explore button after video ends
video.addEventListener("ended", function() {

    heroContent.style.visibility = "visible";
    heroContent.style.opacity = "1";

});

// Open districts page
function openWebsite() {

    window.location.href = "districts.html";

}