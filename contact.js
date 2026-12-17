document.getElementById("contactForm").addEventListener("submit", async event => {
    event.preventDefault();
    const form = event.currentTarget;
    const fields = new FormData(form);
    const button = form.querySelector('button[type="submit"]');
    button.disabled = true;
    try {
        const response = await wildScapeRequest("/api/contact", {
            method: "POST", body: {
                name: fields.get("name"), email: fields.get("email"),
                phone: fields.get("phone"), message: fields.get("message")
            }
        });
        alert(response.message);
        form.reset();
    } catch (error) { alert(error.message); }
    finally { button.disabled = false; }
});
