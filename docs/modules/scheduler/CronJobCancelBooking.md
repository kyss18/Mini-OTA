This is the CronJobCancelBooking module.
# CronJobCancelBooking
i already wrote in class Booking scheduler you need to cancel booking
fist i already write the code to querry all pending booking but rewrite querry to find all booking
with status pending and expried day less than now when querry a list of booking cancel it so the cronjob do it every 30 seconds
and for the response create a booking but not pay yet this endpoint respone more exp for client
and the endpoint intent in createPaymentIntent endpoint check booking exp day if less than now then cancel booking and and return 409 this booking is exp(or canceled)
